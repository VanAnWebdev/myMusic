//! Playback/memory experiment. No account data is embedded or read automatically.
use std::{env, ffi::{CString, c_char, c_int, c_void}, path::{Path, PathBuf}, process::Command, ptr, thread, time::{Duration, Instant}};

fn is_youtube(input: &str) -> bool {
    input.strip_prefix("https://").and_then(|s| s.split('/').next()).is_some_and(|host|
        matches!(host, "youtube.com" | "www.youtube.com" | "music.youtube.com" | "m.youtube.com" | "youtu.be"))
}

fn resolve(input: &str, extractor: Option<&Path>, cookies: Option<&Path>) -> Result<String, String> {
    if !is_youtube(input) { return Ok(input.to_owned()); }
    let mut command = Command::new(extractor.ok_or("YouTube input requires --yt-dlp <path>")?);
    command.args(["--no-playlist", "--no-warnings", "--format", "bestaudio/best", "--get-url"]);
    if let Some(path) = cookies {
        if !path.is_file() { return Err("Cookie file not found".into()); }
        command.arg("--cookies").arg(path);
    }
    let output = command.arg("--").arg(input).output().map_err(|e| format!("Cannot run extractor: {e}"))?;
    if !output.status.success() { return Err("YouTube extraction failed; no playable URL returned".into()); }
    let text = String::from_utf8(output.stdout).map_err(|_| "Invalid extractor output")?;
    let url = text.lines().find(|line| line.starts_with("https://")).ok_or("No HTTPS stream URL returned")?;
    Ok(url.to_owned())
}

#[cfg(windows)]
mod playback {
    use super::*;
    use std::os::windows::ffi::OsStrExt;
    #[link(name = "kernel32")]
    unsafe extern "system" {
        fn LoadLibraryExW(path: *const u16, file: *mut c_void, flags: u32) -> *mut c_void;
        fn GetProcAddress(module: *mut c_void, name: *const u8) -> *mut c_void;
        fn FreeLibrary(module: *mut c_void) -> c_int;
    }
    struct Library(*mut c_void);
    impl Drop for Library { fn drop(&mut self) { unsafe { FreeLibrary(self.0); } } }
    #[repr(C)]
    struct Event { id: c_int, error: c_int, userdata: u64, data: *mut c_void }
    #[repr(C)]
    struct EndFile { reason: c_int, error: c_int }
    type Create = unsafe extern "C" fn() -> *mut c_void;
    type Initialize = unsafe extern "C" fn(*mut c_void) -> c_int;
    type SetOption = unsafe extern "C" fn(*mut c_void, *const c_char, *const c_char) -> c_int;
    type MpvCommand = unsafe extern "C" fn(*mut c_void, *const *const c_char) -> c_int;
    type Wait = unsafe extern "C" fn(*mut c_void, f64) -> *const Event;
    type Destroy = unsafe extern "C" fn(*mut c_void);
    type Version = unsafe extern "C" fn() -> std::ffi::c_ulong;
    struct Player {
        raw: *mut c_void, set_option: SetOption, initialize: Initialize, command: MpvCommand,
        wait: Wait, destroy: Destroy, _library: Library,
    }
    impl Drop for Player { fn drop(&mut self) { unsafe { (self.destroy)(self.raw); } } }
    impl Player {
        fn open(path: &Path) -> Result<Self, String> {
            let path = path.canonicalize().map_err(|_| "libmpv DLL not found")?;
            let wide: Vec<u16> = path.as_os_str().encode_wide().chain(Some(0)).collect();
            // Load dependencies from the explicitly selected DLL directory and system directories.
            let module = unsafe { LoadLibraryExW(wide.as_ptr(), ptr::null_mut(), 0x100 | 0x1000) };
            if module.is_null() { return Err(format!("Cannot load libmpv: {}", std::io::Error::last_os_error())); }
            let library = Library(module);
            macro_rules! symbol { ($name:literal, $ty:ty) => {{
                let raw = unsafe { GetProcAddress(module, concat!($name, "\0").as_ptr()) };
                if raw.is_null() { return Err(concat!("Missing libmpv symbol: ", $name).into()); }
                unsafe { std::mem::transmute::<*mut c_void, $ty>(raw) }
            }} }
            let version = symbol!("mpv_client_api_version", Version);
            if unsafe { version() } >> 16 != 2 { return Err("Unsupported libmpv client ABI".into()); }
            let create = symbol!("mpv_create", Create);
            let initialize = symbol!("mpv_initialize", Initialize);
            let set_option = symbol!("mpv_set_option_string", SetOption);
            let command = symbol!("mpv_command", MpvCommand);
            let wait = symbol!("mpv_wait_event", Wait);
            let destroy = symbol!("mpv_terminate_destroy", Destroy);
            let raw = unsafe { create() };
            if raw.is_null() { return Err("mpv_create failed".into()); }
            Ok(Self { raw, set_option, initialize, command, wait, destroy, _library: library })
        }
        fn option(&self, name: &str, value: &str) -> Result<(), String> {
            let name = CString::new(name).map_err(|_| "Invalid option")?;
            let value = CString::new(value).map_err(|_| "Invalid option value")?;
            if unsafe { (self.set_option)(self.raw, name.as_ptr(), value.as_ptr()) } < 0 { return Err("libmpv option rejected".into()); }
            Ok(())
        }
    }
    pub fn run(dll: &Path, input: &str, seconds: u64, muted: bool) -> Result<(), String> {
        let player = Player::open(dll)?;
        for (name, value) in [("vid", "no"), ("audio-display", "no"), ("terminal", "no"), ("ytdl", "no"), ("volume", "50")] {
            player.option(name, value)?;
        }
        if muted { player.option("mute", "yes")?; }
        if unsafe { (player.initialize)(player.raw) } < 0 { return Err("mpv_initialize failed".into()); }
        let args = [CString::new("loadfile").unwrap(), CString::new(input).map_err(|_| "Input contains a NUL byte")?];
        let pointers = [args[0].as_ptr(), args[1].as_ptr(), ptr::null()];
        if unsafe { (player.command)(player.raw, pointers.as_ptr()) } < 0 { return Err("libmpv rejected input".into()); }
        println!("Rust playback experiment PID={}; limit={}s", std::process::id(), seconds);
        let started = Instant::now();
        while started.elapsed() < Duration::from_secs(seconds) {
            let event = unsafe { (player.wait)(player.raw, 0.2).as_ref() }.ok_or("No event from libmpv")?;
            if event.id == 8 { println!("File loaded; playback started"); }
            if event.id == 1 { break; }
            if event.id == 7 {
                let end = unsafe { (event.data as *const EndFile).as_ref() };
                if event.error < 0 || end.is_some_and(|e| e.error < 0) { return Err("Playback ended with an error".into()); }
                break;
            }
            thread::sleep(Duration::from_millis(10));
        }
        Ok(())
    }
}

fn main() {
    let args: Vec<String> = env::args().skip(1).collect();
    let value = |name: &str| args.iter().position(|arg| arg == name).and_then(|i| args.get(i + 1)).cloned();
    let result = (|| -> Result<(), String> {
        let dll = PathBuf::from(value("--mpv").ok_or("Usage: --mpv <libmpv-2.dll> --input <file-or-URL> [--yt-dlp <exe>] [--cookies <file>] [--seconds 180] [--mute]")?);
        let input = value("--input").ok_or("--input is required")?;
        let seconds: u64 = value("--seconds").unwrap_or("180".into()).parse().map_err(|_| "Invalid duration")?;
        if !(1..=600).contains(&seconds) { return Err("Duration must be 1–600 seconds".into()); }
        let extractor = value("--yt-dlp").map(PathBuf::from);
        let cookies = value("--cookies").map(PathBuf::from);
        let resolved = resolve(&input, extractor.as_deref(), cookies.as_deref())?;
        #[cfg(windows)]
        return playback::run(&dll, &resolved, seconds, args.iter().any(|arg| arg == "--mute"));
        #[cfg(not(windows))]
        { let _ = (dll, resolved, seconds); Err("This experiment targets Windows".into()) }
    })();
    if let Err(error) = result { eprintln!("{error}"); std::process::exit(1); }
}

#[cfg(test)]
mod tests {
    use super::*;
    #[test] fn youtube_hosts_are_exact() {
        assert!(is_youtube("https://www.youtube.com/watch?v=test"));
        assert!(is_youtube("https://youtu.be/test"));
        assert!(!is_youtube("https://www.youtube.com.example.org/watch"));
        assert!(!is_youtube("https://youtube.com@evil.example/watch"));
    }
    #[test] fn files_do_not_invoke_an_extractor() {
        assert_eq!(resolve("test.wav", None, None).unwrap(), "test.wav");
        assert!(resolve("https://youtu.be/test", None, None).is_err());
    }
}
