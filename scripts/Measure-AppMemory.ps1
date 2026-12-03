param(
    [Parameter(Mandatory = $true)][int]$RootProcessId,
    [Parameter(Mandatory = $true)][ValidateSet('open', 'playing', 'tray')][string]$Phase,
    [ValidateRange(1, 600)][int]$Seconds = 60,
    [string]$OutputDirectory = (Join-Path $PSScriptRoot '../memory-results')
)
$ErrorActionPreference = 'Stop'
if (-not ('AppMemoryProcessTree' -as [type])) {
    Add-Type -TypeDefinition @'
using System;
using System.Collections.Generic;
using System.Runtime.InteropServices;
public static class AppMemoryProcessTree {
    [StructLayout(LayoutKind.Sequential, CharSet = CharSet.Unicode)]
    public struct Entry {
        public uint dwSize, cntUsage, ProcessId;
        public UIntPtr Heap;
        public uint ModuleId, Threads, ParentProcessId;
        public int Priority;
        public uint Flags;
        [MarshalAs(UnmanagedType.ByValTStr, SizeConst = 260)] public string Name;
    }
    [DllImport("kernel32.dll", SetLastError=true)] static extern IntPtr CreateToolhelp32Snapshot(uint flags, uint processId);
    [DllImport("kernel32.dll", CharSet=CharSet.Unicode, SetLastError=true)] static extern bool Process32FirstW(IntPtr snapshot, ref Entry entry);
    [DllImport("kernel32.dll", CharSet=CharSet.Unicode, SetLastError=true)] static extern bool Process32NextW(IntPtr snapshot, ref Entry entry);
    [DllImport("kernel32.dll")] static extern bool CloseHandle(IntPtr handle);
    public static Entry[] Read() {
        var handle = CreateToolhelp32Snapshot(2, 0);
        if (handle == new IntPtr(-1)) throw new System.ComponentModel.Win32Exception();
        try {
            var entry = new Entry(); entry.dwSize = (uint)Marshal.SizeOf(typeof(Entry));
            var result = new List<Entry>();
            if (!Process32FirstW(handle, ref entry)) throw new System.ComponentModel.Win32Exception();
            do { result.Add(entry); } while (Process32NextW(handle, ref entry));
            return result.ToArray();
        } finally { CloseHandle(handle); }
    }
}
'@
}
$rootProcess = Get-Process -Id $RootProcessId
$rootStarted = $rootProcess.StartTime
New-Item -ItemType Directory -Path $OutputDirectory -Force | Out-Null
$rows = for ($sample = 0; $sample -lt $Seconds; $sample++) {
    $rootProcess.Refresh()
    if ($rootProcess.HasExited -or $rootProcess.StartTime -ne $rootStarted) { throw 'The app exited during measurement.' }
    $processIds = [System.Collections.Generic.HashSet[int]]::new()
    [void]$processIds.Add($RootProcessId)
    $inventory = [AppMemoryProcessTree]::Read()
    do {
        $added = $false
        foreach ($item in $inventory) {
            if ($processIds.Contains([int]$item.ParentProcessId) -and $processIds.Add([int]$item.ProcessId)) { $added = $true }
        }
    } while ($added)
    $processes = @($processIds | ForEach-Object { Get-Process -Id $_ -ErrorAction SilentlyContinue })
    $privateBytes = ($processes | Measure-Object PrivateMemorySize64 -Sum).Sum
    $workingBytes = ($processes | Measure-Object WorkingSet64 -Sum).Sum
    [pscustomobject]@{
        RecordedAt = [DateTimeOffset]::UtcNow.ToString('o')
        Phase = $Phase
        RootProcessId = $RootProcessId
        ProcessCount = $processes.Count
        PrivateMB = [math]::Round($privateBytes / 1MB, 2)
        WorkingSetMB = [math]::Round($workingBytes / 1MB, 2)
    }
    Start-Sleep -Seconds 1
}
$destination = Join-Path $OutputDirectory ("{0}-{1}.csv" -f $Phase, (Get-Date -Format 'yyyyMMdd-HHmmss'))
$rows | Export-Csv -LiteralPath $destination -NoTypeInformation -Encoding UTF8
$rows | Measure-Object PrivateMB, WorkingSetMB -Average -Minimum -Maximum
Write-Output "Saved: $destination"
