# Prompt tiếp tục công việc — cập nhật 30/11/2026

Đọc `AGENTS.md`, `docs/agents/implementation-status.md`, rồi `04-open-bugs.md`.
Giữ mọi thay đổi trên nhánh `codex/…`; không push/merge main và không phát hành khi chủ app chưa duyệt.

Các nhánh local hiện có:

- `codex/desktop-utilities`: lịch sử tìm kiếm, tiện ích hàng đợi/khay, sửa xác thực YouTube.
- `codex/youtube-search`: thêm tab video YouTube thường, kế thừa nhánh tiện ích.
- `codex/rust-lite-spike`: kế thừa hai nhánh trên và thêm thí nghiệm Rust cùng bàn giao mới nhất.

Không làm lại các tính năng đã đánh dấu xong trong `implementation-status.md`.
Kế tiếp, thực hiện theo thứ tự chủ app yêu cầu:

1. Cho chủ app thử bản Windows bằng profile riêng, xác nhận sửa lỗi phát/tải nhạc trong phiên đăng nhập.
   Dòng `Get Lyrics Error: StandaloneCoroutine was cancelled` không đủ để xác định lỗi 403.
2. Đo RAM đủ ba trạng thái bằng `scripts/Measure-AppMemory.ps1`, theo `docs/agents/memory-test.md`.
   Không điều khiển cửa sổ trong lúc chủ app đang thao tác trên máy.
3. Kiểm thử tab YouTube với tài khoản thật; parser/compile đã qua và API Kotlin đã trả 20 video
   cho truy vấn thử không đăng nhập. Hiện chỉ có trang kết quả video đầu tiên.
4. Đánh giá tiếp `experiments/rust-lite` sau khi có dữ liệu so sánh cùng điều kiện.
   Bản Rust hiện chỉ là CLI audio core, chưa có UI/khay/SMTC/tìm kiếm; không coi số RAM của nó là
   bằng chứng cho app đầy đủ. Không viết lại Android.

Kiểm tra đã chạy: Windows createDistributable, 7 test queue, 18 test scraper, SQL lịch sử,
2 test Rust và phát WAV qua libmpv. Full composeApp suite còn 3 lỗi ở icon/ảnh local;
đọc tình trạng cụ thể trong implementation-status, không báo toàn bộ test đã xanh.

GitHub chưa có credential ghi trong phiên trước, nên các nhánh chưa được push. Có thể nhập
Git bundle được bàn giao vào một clone có base `e3e6278`, rồi push đúng các nhánh `codex/…`
sau khi tài khoản GitHub đã được kết nối. Không yêu cầu người dùng gửi token/cookie/API key vào chat.

Trả lời bằng tiếng Việt: đã làm gì, bằng chứng kiểm thử, phần chưa xác nhận và bước kế tiếp.
