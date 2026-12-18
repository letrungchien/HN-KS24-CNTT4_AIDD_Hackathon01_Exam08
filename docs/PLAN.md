# PLAN – các bước giao việc cho agent

Mỗi bước: giao 1 việc nhỏ → agent sửa → **tự chạy** cách kiểm → commit. Không sang bước sau khi bước trước chưa xanh.
Chuẩn bị chung: sửa `DB_PASSWORD` trong `tutorhub-sessions/.env`, nạp `database/init.sql`, chạy backend bằng `gradlew bootRun`.

| # | Việc | Tệp dự kiến | Cách kiểm |
|---|---|---|---|
| 0 | Commit starter-kit chưa sửa; viết AGENTS.md, SPEC.md, PLAN.md | `AGENTS.md`, `docs/*` | `git log --oneline` có commit đầu là starter-kit |
| 1 | Sửa thứ tự danh sách (date desc, start asc, id asc) | `TutoringSessionRepository`, `SessionService` | `curl.exe "localhost:8080/api/sessions"` → ngày 2026-12-23 là #1, #3, #2; thêm `?status=PENDING` vẫn đúng thứ tự |
| 2 | Lọc `studentId` (400/404) + ô chọn học viên | `SessionController`, `SessionService`, `sessionsApi.js`, `App.jsx` | `?studentId=3`, `?studentId=3&status=PENDING`, `?studentId=abc` → 400, `?studentId=99` → 404 |
| 3 | Xác nhận buổi + nút Xác nhận | như trên | confirm #3 → 200 CONFIRMED; #19 → 409; #1 → 409; #999 → 404 |
| 4 | Bảng `session_extensions` + API thêm giờ + lịch sử | `model/SessionExtension`, `repository/SessionExtensionRepository`, `SessionService`, `SessionController` | Các ca 4.2 trong SPEC (phí 100%/150%/vắt mốc, 21:00, hạn mức tuần, lần 3, 400/404/409); `SELECT * FROM session_extensions` có dòng |
| 5 | UI Thêm giờ + xem lịch sử | `App.jsx`, `sessionsApi.js`, `styles.css` | Bấm Thêm giờ, F5 trang, mở Lịch sử vẫn thấy |
| 6 | Hoàn thành buổi + điểm + rút ngắn (`taughtHours`) | `dto`, `SessionService`, `SessionController`, `TutoringSession` | Các ca 4.3 trong SPEC (#10 dùng 40 điểm → 460.000/46/46; #1 taughtHours=1 → 200.000/20) |
| 7 | Báo cáo from/to + UI báo cáo | `ReportController`, `ReportService`, `App.jsx` | `from=2026-12-01&to=2026-12-31` → 6/3/33%/2.470.000; `from>to` → 400 |
| 8 | Kiểm thử lại toàn bộ với init.sql gốc, `npm run build`, ghi bằng chứng | `submission.md` | Kết quả curl thật dán vào submission.md; `git status` sạch |
