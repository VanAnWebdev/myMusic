# Đo RAM trên Windows

Chưa có kết quả đo thực tế. Không dùng con số 40–120 MB trong tài liệu cũ làm cam kết.

1. Dùng bản Release; đóng app khác đang build. Ghi phiên bản Windows, RAM máy, phiên bản app.
2. Mở Task Manager, tab Details, lấy PID của SimpMusic.exe. Với bản chạy Java, lấy PID của
   tiến trình Java chạy app, không lấy Gradle daemon. Script chỉ đọc số liệu, không đóng app.
3. Mở cửa sổ, không phát nhạc, chờ 60 giây. Chạy:
   `./scripts/Measure-AppMemory.ps1 -RootProcessId 1234 -Phase open`
4. Phát một bài cố định, chờ 60 giây, đo với `-Phase playing`.
5. Thu xuống khay, vẫn phát cùng bài, chờ 60 giây, đo với `-Phase tray`.
6. Lặp lại 3 lượt. Dùng cùng ảnh bìa, hiệu ứng, lời bài hát, hàng đợi, chất lượng âm thanh
   và trạng thái đăng nhập khi so Kotlin với Rust.

Script cộng cả cây tiến trình, ghi Private Bytes và Working Set. Working Set tổng có thể đếm
trùng trang dùng chung; không coi nó là bộ nhớ độc quyền. `K32EmptyWorkingSet` có thể giảm
Working Set mà Private Bytes không giảm tương ứng. Không cộng thêm RSS của Gradle vào app.
Các cột `MB` trong CSV dùng đơn vị `1MB` của PowerShell, tức MiB (1.048.576 byte).

File CSV nằm trong `memory-results/` (không commit kết quả cá nhân). Với WebView2 tách nhóm
trong Task Manager, cần xác nhận cây tiến trình bao phủ đủ các tiến trình của app.
