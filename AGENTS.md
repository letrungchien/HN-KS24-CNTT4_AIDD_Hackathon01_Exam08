# AGENTS.md – Quy ước dự án TutorHub (tutorhub-sessions)

Tệp này là luật làm việc cho mọi coding agent trong repo. Mỗi quy ước đều có cách kiểm chứng.

## 1. Cấu trúc và phạm vi được sửa

| Được sửa | Không được sửa |
|---|---|
| `tutorhub-sessions/backend/src/**` | `sample-agent.diff` (chỉ đọc, dùng cho mục 4.4) |
| `tutorhub-sessions/frontend/src/**` | `tutorhub-sessions/database/init.sql` (giảng viên chấm bằng init.sql gốc) |
| `docs/**`, `AGENTS.md`, `submission.md` | `tutorhub-sessions/.env` (không commit), `TUTORHUB_TODAY` |
| | `build.gradle`, `package.json`, `vite.config.js` (không thêm thư viện) |

Kiểm chứng: `git diff --stat <commit đầu> HEAD` chỉ liệt kê các đường dẫn ở cột trái.

## 2. Công nghệ và lệnh

- Backend: Java 17, Spring Boot 3.3, JPA, MySQL 8. Chạy: `cd tutorhub-sessions/backend; .\gradlew.bat bootRun` (cổng 8080).
- Frontend: React 18 + Vite. Chạy: `cd tutorhub-sessions/frontend; npm install; npm run dev` (cổng 5173). Build: `npm run build` phải không lỗi.
- Nạp lại dữ liệu mẫu (dừng backend trước): `Get-Content database/init.sql | mysql -u root -p`.
- Kiểm tra sống: `curl.exe http://localhost:8080/api/health` → `"today":"2026-12-23"`.

## 3. Quy tắc mã

1. Mọi tên tệp, lớp, biến, hàm, bảng, cột mới bằng **tiếng Anh có nghĩa** (VD `session_extensions`, `extendSession`). Chữ hiển thị trên giao diện bằng tiếng Việt.
2. **Không viết cứng dữ liệu mẫu**: không có id, ngày, giờ, số tiền của init.sql trong mã. Ngày hiện tại chỉ lấy qua `SessionService.getToday()`.
   Kiểm chứng: `git grep -nE "2026-12|400000|180000" -- tutorhub-sessions/backend/src tutorhub-sessions/frontend/src` chỉ được ra giá trị mặc định có sẵn (`tutorhub.today`) và `INITIAL_FORM` của biểu mẫu.
3. Logic nghiệp vụ nằm trong `service/`; controller chỉ nhận tham số và trả `Map` JSON. Lỗi nghiệp vụ ném `ApiException(status, message)` → JSON `{ "error": "..." }`.
4. Mã lỗi: **400** dữ liệu sai, **404** không tìm thấy, **409** vi phạm trạng thái/quy tắc. Không để lộ lỗi 500 cho dữ liệu đầu vào sai (VD chữ thay cho số).
5. Tiền và điểm là `int` (VND nguyên). Phép tính phần trăm dùng số nguyên, không dùng `double` (tránh lỗi làm tròn và lỗi chia nguyên `150/100 = 1`).
6. Thao tác ghi nhiều bảng (thêm giờ + lịch sử; hoàn thành + điểm học viên) đặt trong `@Transactional`.
7. Bảng mới do Hibernate tạo (`ddl-auto=update`) để chạy được với init.sql gốc; không sửa init.sql.
8. Danh sách buổi luôn sắp: ngày học giảm dần → giờ bắt đầu tăng dần → id tăng dần (sắp trong DB, lọc sau không đổi thứ tự).

## 4. Cách làm việc với agent

- Mỗi lần giao việc chỉ một bước trong `docs/PLAN.md`; agent phải nêu tệp sẽ sửa trước khi sửa.
- Sau mỗi bước: `.\gradlew.bat compileJava` (hoặc `bootRun`) + gọi `curl.exe` theo ca kiểm trong `docs/SPEC.md`; frontend chạy `npm run build`.
- Không chấp nhận báo cáo "đã chạy được" của agent: người làm tự chạy lệnh và chép kết quả thật vào `submission.md`.
- Commit sau mỗi bước xanh, message dạng `feat(4.x): ...` / `fix(4.1): ...` / `docs: ...`.

## 5. Git

- Không commit: `.env`, `backend/build/`, `backend/.gradle/`, `frontend/node_modules/`, `frontend/dist/` (đã có trong `tutorhub-sessions/.gitignore`).
  Kiểm chứng: `git ls-files | Select-String "\.env$|node_modules|/build/|\.gradle/"` không ra dòng nào (ngoài `.env.example`).
- Trước khi nộp: `git status` sạch.
