# PHIẾU NỘP BÀI – HACKATHON 01

- **Mã đề:** 08
- **Họ và tên:**
- **Lớp:** HN-KS24-CNTT4
- **Link repository GitHub:** https://github.com/letrungchien/HN-KS24-CNTT4_AIDD_Hackathon01_Exam08
- **Hệ điều hành:** Windows 11
- **Phiên bản Java, Node.js:** Java 17.0.14 (Temurin), Node.js 22.18.0, MySQL 8.0

---

## 1. Tài liệu chuẩn bị trước khi giao việc cho agent (mục 4.5)

Ghi đường dẫn các tệp quy ước dự án, đặc tả và kế hoạch trong repository (giảng viên chấm trực tiếp trên các tệp này). Ghi rõ tệp và mục chứa quyết định của bạn về trường hợp buổi học bị rút ngắn do gia sư (mục 4.3):

```text
- Quy ước dự án cho agent:  AGENTS.md      (phạm vi được sửa, lệnh chạy, quy tắc mã, cách kiểm chứng từng quy tắc)
- Đặc tả:                   docs/SPEC.md   (API, bảng session_extensions, trường hợp biên, phạm vi KHÔNG làm)
- Kế hoạch chia bước:       docs/PLAN.md   (8 bước, mỗi bước có tệp dự kiến + cách kiểm)
- Quyết định buổi rút ngắn do gia sư: docs/SPEC.md, mục "4.3 > Quy tắc tự quyết: buổi bị rút ngắn do gia sư"
  Tóm tắt: nhân viên nhập "Số giờ thực dạy" (taughtHours) trong ô Hoàn thành buổi trên giao diện;
  học viên trả total = (price + extensionFee) × taughtHours ÷ hours (phần nguyên);
  trần 30% và điểm cộng tính trên số tiền đã giảm; lưu sessions.taught_hours.
  Mã: SessionService.completeSession / chargeableTotal.
```

---

## 2. Bằng chứng chạy thật – mục 4.1 (Thứ tự danh sách, lọc theo học viên, xác nhận buổi)

Chạy liên tiếp 4.1 → 4.2 → 4.3 trên init.sql gốc vừa nạp (TODAY = 2026-12-23), backend chạy bằng `gradlew bootRun`. JSON của buổi học được rút gọn bằng một script nhỏ thành dòng `#id ngày giờ trạng thái ...` (giá trị giữ nguyên). Dòng `$` là lệnh, dòng `HTTP` là mã trạng thái + kết quả thật.

Ghi đầu vào và kết quả chạy thật: ca thành công và ca lỗi (VD: thứ tự các buổi ngày `2026-12-23`, lọc học viên 3, `studentId` sai, học viên không tồn tại, xác nhận buổi đã qua, xác nhận buổi không tồn tại).

```shell
$ curl.exe -X GET "http://localhost:8080/api/sessions"
$ curl.exe -X GET "http://localhost:8080/api/sessions?status=PENDING"
$ curl.exe -X GET "http://localhost:8080/api/sessions?studentId=3"
$ curl.exe -X GET "http://localhost:8080/api/sessions?studentId=3&status=PENDING"
$ curl.exe -X GET "http://localhost:8080/api/sessions?studentId=abc"
$ curl.exe -X GET "http://localhost:8080/api/sessions?studentId=0"
$ curl.exe -X GET "http://localhost:8080/api/sessions?studentId=-2"
$ curl.exe -X GET "http://localhost:8080/api/sessions?studentId=99"
$ curl.exe -X POST "http://localhost:8080/api/sessions/3/confirm"
$ curl.exe -X POST "http://localhost:8080/api/sessions/19/confirm"
$ curl.exe -X POST "http://localhost:8080/api/sessions/1/confirm"
$ curl.exe -X POST "http://localhost:8080/api/sessions/999/confirm"
```

```text
$ curl.exe -X GET "http://localhost:8080/api/sessions"
HTTP 200  (22 sessions)
  #20 2026-12-30 20:00-21:00 1h student=4 PENDING price=200000 extCount=0 extFee=0
  #18 2026-12-29 09:00-11:00 2h student=2 PENDING price=300000 extCount=0 extFee=0
  #7 2026-12-28 10:00-13:00 3h student=3 PENDING price=200000 extCount=2 extFee=400000
  #8 2026-12-27 15:00-17:00 2h student=4 CONFIRMED price=360000 extCount=0 extFee=0
  #5 2026-12-26 17:00-19:00 2h student=1 CONFIRMED price=300000 extCount=0 extFee=0
  #9 2026-12-25 08:00-10:00 2h student=1 CANCELLED price=320000 extCount=0 extFee=0
  #21 2026-12-24 10:00-12:00 2h student=1 PENDING price=500000 extCount=0 extFee=0
  #4 2026-12-24 14:00-16:00 2h student=4 PENDING price=320000 extCount=0 extFee=0
  #6 2026-12-24 19:00-20:00 1h student=2 CONFIRMED price=220000 extCount=0 extFee=0
  #1 2026-12-23 09:00-11:00 2h student=1 CONFIRMED price=400000 extCount=0 extFee=0
  #3 2026-12-23 09:00-10:00 1h student=3 PENDING price=250000 extCount=0 extFee=0
  #2 2026-12-23 18:00-20:00 2h student=2 PENDING price=360000 extCount=0 extFee=0
  #10 2026-12-22 18:00-20:00 2h student=2 CONFIRMED price=500000 extCount=0 extFee=0
  #11 2026-12-21 16:00-18:00 2h student=3 COMPLETED price=300000 extCount=0 extFee=0 pointsUsed=0 paid=300000 earned=30 completedDate=2026-12-21
  #22 2026-12-21 19:00-21:00 2h student=2 COMPLETED price=320000 extCount=0 extFee=0 pointsUsed=20 paid=300000 earned=30 completedDate=2026-12-21
  #19 2026-12-20 18:00-19:00 1h student=3 PENDING price=180000 extCount=0 extFee=0
  #12 2026-12-19 09:00-12:00 3h student=4 COMPLETED price=660000 extCount=0 extFee=0 pointsUsed=50 paid=610000 earned=61 completedDate=2026-12-19
  #13 2026-12-18 19:00-21:00 2h student=2 COMPLETED price=200000 extCount=1 extFee=300000 pointsUsed=0 paid=500000 earned=50 completedDate=2026-12-18
  #14 2026-12-17 17:00-19:00 2h student=1 CANCELLED price=360000 extCount=0 extFee=0
  #15 2026-12-16 14:00-16:00 2h student=3 COMPLETED price=320000 extCount=0 extFee=0 pointsUsed=0 paid=320000 earned=32 completedDate=2026-12-16
  #16 2026-12-15 10:00-12:00 2h student=4 CANCELLED price=500000 extCount=0 extFee=0
  #17 2026-12-12 15:00-17:00 2h student=1 COMPLETED price=440000 extCount=0 extFee=0 pointsUsed=0 paid=440000 earned=44 completedDate=2026-12-12

$ curl.exe -X GET "http://localhost:8080/api/sessions?status=PENDING"
HTTP 200  (8 sessions)
  #20 2026-12-30 20:00-21:00 1h student=4 PENDING price=200000 extCount=0 extFee=0
  #18 2026-12-29 09:00-11:00 2h student=2 PENDING price=300000 extCount=0 extFee=0
  #7 2026-12-28 10:00-13:00 3h student=3 PENDING price=200000 extCount=2 extFee=400000
  #21 2026-12-24 10:00-12:00 2h student=1 PENDING price=500000 extCount=0 extFee=0
  #4 2026-12-24 14:00-16:00 2h student=4 PENDING price=320000 extCount=0 extFee=0
  #3 2026-12-23 09:00-10:00 1h student=3 PENDING price=250000 extCount=0 extFee=0
  #2 2026-12-23 18:00-20:00 2h student=2 PENDING price=360000 extCount=0 extFee=0
  #19 2026-12-20 18:00-19:00 1h student=3 PENDING price=180000 extCount=0 extFee=0

$ curl.exe -X GET "http://localhost:8080/api/sessions?studentId=3"
HTTP 200  (5 sessions)
  #7 2026-12-28 10:00-13:00 3h student=3 PENDING price=200000 extCount=2 extFee=400000
  #3 2026-12-23 09:00-10:00 1h student=3 PENDING price=250000 extCount=0 extFee=0
  #11 2026-12-21 16:00-18:00 2h student=3 COMPLETED price=300000 extCount=0 extFee=0 pointsUsed=0 paid=300000 earned=30 completedDate=2026-12-21
  #19 2026-12-20 18:00-19:00 1h student=3 PENDING price=180000 extCount=0 extFee=0
  #15 2026-12-16 14:00-16:00 2h student=3 COMPLETED price=320000 extCount=0 extFee=0 pointsUsed=0 paid=320000 earned=32 completedDate=2026-12-16

$ curl.exe -X GET "http://localhost:8080/api/sessions?studentId=3&status=PENDING"
HTTP 200  (3 sessions)
  #7 2026-12-28 10:00-13:00 3h student=3 PENDING price=200000 extCount=2 extFee=400000
  #3 2026-12-23 09:00-10:00 1h student=3 PENDING price=250000 extCount=0 extFee=0
  #19 2026-12-20 18:00-19:00 1h student=3 PENDING price=180000 extCount=0 extFee=0

$ curl.exe -X GET "http://localhost:8080/api/sessions?studentId=abc"
HTTP 400  {"error":"studentId must be a positive integer"}

$ curl.exe -X GET "http://localhost:8080/api/sessions?studentId=0"
HTTP 400  {"error":"studentId must be a positive integer"}

$ curl.exe -X GET "http://localhost:8080/api/sessions?studentId=-2"
HTTP 400  {"error":"studentId must be a positive integer"}

$ curl.exe -X GET "http://localhost:8080/api/sessions?studentId=99"
HTTP 404  {"error":"Student not found"}

$ curl.exe -X POST "http://localhost:8080/api/sessions/3/confirm"
HTTP 200  {"session":"#3 2026-12-23 09:00-10:00 1h student=3 CONFIRMED price=250000 extCount=0 extFee=0"}

$ curl.exe -X POST "http://localhost:8080/api/sessions/19/confirm"
HTTP 409  {"error":"The session date has already passed"}

$ curl.exe -X POST "http://localhost:8080/api/sessions/1/confirm"
HTTP 409  {"error":"Only PENDING sessions can be confirmed"}

$ curl.exe -X POST "http://localhost:8080/api/sessions/999/confirm"
HTTP 404  {"error":"Session not found"}
```

Thao tác trên giao diện (http://localhost:5173, sau khi nạp lại init.sql): chọn "Le Bao Anh" ở ô lọc học viên → bảng còn #7, #3, #11, #19, #15 (đúng thứ tự); bấm "Xác nhận" ở #3 → banner "Đã xác nhận buổi #3", trạng thái thành "Đã xác nhận".

---

## 3. Bằng chứng chạy thật – mục 4.2 (Thêm giờ và lịch sử)

Ghi các ca: giờ thêm trước 18:00, giờ thêm vắt qua mốc 18:00, buổi dài hơn 3 giờ sau khi thêm, kết thúc đúng 21:00, kết thúc sau 21:00, vượt hạn mức giờ/tuần, thêm giờ lần 3, số giờ thêm sai, buổi đã qua, xem lịch sử.

```shell
$ curl.exe -X POST "http://localhost:8080/api/sessions/4/extensions" -H "Content-Type: application/json" -d '{"extraHours":2}'
$ curl.exe -X POST "http://localhost:8080/api/sessions/8/extensions" -H "Content-Type: application/json" -d '{"extraHours":2}'
$ curl.exe -X POST "http://localhost:8080/api/sessions/2/extensions" -H "Content-Type: application/json" -d '{"extraHours":1}'
$ curl.exe -X POST "http://localhost:8080/api/sessions/18/extensions" -H "Content-Type: application/json" -d '{"extraHours":2}'
$ curl.exe -X POST "http://localhost:8080/api/sessions/20/extensions" -H "Content-Type: application/json" -d '{"extraHours":1}'
$ curl.exe -X POST "http://localhost:8080/api/sessions/5/extensions" -H "Content-Type: application/json" -d '{"extraHours":1}'
$ curl.exe -X POST "http://localhost:8080/api/sessions/4/extensions" -H "Content-Type: application/json" -d '{"extraHours":1}'
$ curl.exe -X POST "http://localhost:8080/api/sessions/4/extensions" -H "Content-Type: application/json" -d '{"extraHours":1}'
$ curl.exe -X POST "http://localhost:8080/api/sessions/7/extensions" -H "Content-Type: application/json" -d '{"extraHours":1}'
$ curl.exe -X POST "http://localhost:8080/api/sessions/6/extensions" -H "Content-Type: application/json" -d '{"extraHours":0}'
$ curl.exe -X POST "http://localhost:8080/api/sessions/6/extensions" -H "Content-Type: application/json" -d '{"extraHours":3}'
$ curl.exe -X POST "http://localhost:8080/api/sessions/6/extensions" -H "Content-Type: application/json" -d '{"extraHours":"abc"}'
$ curl.exe -X POST "http://localhost:8080/api/sessions/6/extensions" -H "Content-Type: application/json" -d '{}'
$ curl.exe -X POST "http://localhost:8080/api/sessions/19/extensions" -H "Content-Type: application/json" -d '{"extraHours":1}'
$ curl.exe -X POST "http://localhost:8080/api/sessions/11/extensions" -H "Content-Type: application/json" -d '{"extraHours":1}'
$ curl.exe -X POST "http://localhost:8080/api/sessions/999/extensions" -H "Content-Type: application/json" -d '{"extraHours":1}'
$ curl.exe -X GET "http://localhost:8080/api/sessions/4/extensions"
$ mysql -u root -p -e "SELECT * FROM tutorhub_db.session_extensions"
```

```text
$ curl.exe -X POST "http://localhost:8080/api/sessions/4/extensions" -H "Content-Type: application/json" -d '{"extraHours":2}'
HTTP 200  {"fee":320000,"session":"#4 2026-12-24 14:00-18:00 4h student=4 PENDING price=320000 extCount=1 extFee=320000","history":[{"id":1,"sessionId":4,"oldEndTime":"16:00","newEndTime":"18:00","extraHours":2,"fee":320000,"createdDate":"2026-12-23"}]}

$ curl.exe -X POST "http://localhost:8080/api/sessions/8/extensions" -H "Content-Type: application/json" -d '{"extraHours":2}'
HTTP 200  {"fee":450000,"session":"#8 2026-12-27 15:00-19:00 4h student=4 CONFIRMED price=360000 extCount=1 extFee=450000","history":[{"id":2,"sessionId":8,"oldEndTime":"17:00","newEndTime":"19:00","extraHours":2,"fee":450000,"createdDate":"2026-12-23"}]}

$ curl.exe -X POST "http://localhost:8080/api/sessions/2/extensions" -H "Content-Type: application/json" -d '{"extraHours":1}'
HTTP 200  {"fee":270000,"session":"#2 2026-12-23 18:00-21:00 3h student=2 PENDING price=360000 extCount=1 extFee=270000","history":[{"id":3,"sessionId":2,"oldEndTime":"20:00","newEndTime":"21:00","extraHours":1,"fee":270000,"createdDate":"2026-12-23"}]}

$ curl.exe -X POST "http://localhost:8080/api/sessions/18/extensions" -H "Content-Type: application/json" -d '{"extraHours":2}'
HTTP 200  {"fee":300000,"session":"#18 2026-12-29 09:00-13:00 4h student=2 PENDING price=300000 extCount=1 extFee=300000","history":[{"id":4,"sessionId":18,"oldEndTime":"11:00","newEndTime":"13:00","extraHours":2,"fee":300000,"createdDate":"2026-12-23"}]}

$ curl.exe -X POST "http://localhost:8080/api/sessions/20/extensions" -H "Content-Type: application/json" -d '{"extraHours":1}'
HTTP 409  {"error":"The session must end by 21:00"}

$ curl.exe -X POST "http://localhost:8080/api/sessions/5/extensions" -H "Content-Type: application/json" -d '{"extraHours":1}'
HTTP 409  {"error":"Student weekly hour limit exceeded"}

$ curl.exe -X POST "http://localhost:8080/api/sessions/4/extensions" -H "Content-Type: application/json" -d '{"extraHours":1}'
HTTP 200  {"fee":240000,"session":"#4 2026-12-24 14:00-19:00 5h student=4 PENDING price=320000 extCount=2 extFee=560000","history":[{"id":1,"sessionId":4,"oldEndTime":"16:00","newEndTime":"18:00","extraHours":2,"fee":320000,"createdDate":"2026-12-23"},{"id":5,"sessionId":4,"oldEndTime":"18:00","newEndTime":"19:00","extraHours":1,"fee":240000,"createdDate":"2026-12-23"}]}

$ curl.exe -X POST "http://localhost:8080/api/sessions/4/extensions" -H "Content-Type: application/json" -d '{"extraHours":1}'
HTTP 409  {"error":"A session can get extra hours at most 2 times"}

$ curl.exe -X POST "http://localhost:8080/api/sessions/7/extensions" -H "Content-Type: application/json" -d '{"extraHours":1}'
HTTP 409  {"error":"A session can get extra hours at most 2 times"}

$ curl.exe -X POST "http://localhost:8080/api/sessions/6/extensions" -H "Content-Type: application/json" -d '{"extraHours":0}'
HTTP 400  {"error":"extraHours must be 1 or 2"}

$ curl.exe -X POST "http://localhost:8080/api/sessions/6/extensions" -H "Content-Type: application/json" -d '{"extraHours":3}'
HTTP 400  {"error":"extraHours must be 1 or 2"}

$ curl.exe -X POST "http://localhost:8080/api/sessions/6/extensions" -H "Content-Type: application/json" -d '{"extraHours":"abc"}'
HTTP 400  {"error":"extraHours must be a whole number"}

$ curl.exe -X POST "http://localhost:8080/api/sessions/6/extensions" -H "Content-Type: application/json" -d '{}'
HTTP 400  {"error":"extraHours must be 1 or 2"}

$ curl.exe -X POST "http://localhost:8080/api/sessions/19/extensions" -H "Content-Type: application/json" -d '{"extraHours":1}'
HTTP 409  {"error":"The session date has already passed"}

$ curl.exe -X POST "http://localhost:8080/api/sessions/11/extensions" -H "Content-Type: application/json" -d '{"extraHours":1}'
HTTP 409  {"error":"Only PENDING or CONFIRMED sessions can get extra hours"}

$ curl.exe -X POST "http://localhost:8080/api/sessions/999/extensions" -H "Content-Type: application/json" -d '{"extraHours":1}'
HTTP 404  {"error":"Session not found"}

$ curl.exe -X GET "http://localhost:8080/api/sessions/4/extensions"
HTTP 200  {"history":[{"id":1,"sessionId":4,"oldEndTime":"16:00","newEndTime":"18:00","extraHours":2,"fee":320000,"createdDate":"2026-12-23"},{"id":5,"sessionId":4,"oldEndTime":"18:00","newEndTime":"19:00","extraHours":1,"fee":240000,"createdDate":"2026-12-23"}]}

$ mysql -u root -p -e "SELECT * FROM tutorhub_db.session_extensions"
+----+--------------+-------------+--------+-----------------+-----------------+------------+
| id | created_date | extra_hours | fee    | new_end_time    | old_end_time    | session_id |
+----+--------------+-------------+--------+-----------------+-----------------+------------+
|  1 | 2026-12-23   |           2 | 320000 | 18:00:00.000000 | 16:00:00.000000 |          4 |
|  2 | 2026-12-23   |           2 | 450000 | 19:00:00.000000 | 17:00:00.000000 |          8 |
|  3 | 2026-12-23   |           1 | 270000 | 21:00:00.000000 | 20:00:00.000000 |          2 |
|  4 | 2026-12-23   |           2 | 300000 | 13:00:00.000000 | 11:00:00.000000 |         18 |
|  5 | 2026-12-23   |           1 | 240000 | 19:00:00.000000 | 18:00:00.000000 |          4 |
+----+--------------+-------------+--------+-----------------+-----------------+------------+
```

Thao tác trên giao diện: bấm "Thêm giờ" ở #3 (09:00–10:00, gia sư 250.000), chọn 1 giờ, "Lưu thêm giờ" → banner "Đã thêm 1 giờ cho buổi #3, phí lần này 250.000 VND (kết thúc 11:00)". Tải lại trang (F5), bấm "Lịch sử" ở #3 → vẫn hiện: Lần 1 | 10:00 | 11:00 | 1 | 250.000 VND | 2026-12-23.

---

## 4. Bằng chứng chạy thật – mục 4.3 (Hoàn thành buổi, điểm thưởng và báo cáo)

Ghi các ca: hoàn thành không dùng điểm, dùng điểm, dùng đúng mức tối đa, dùng quá 30%, dùng quá số điểm đang có, số điểm sai, buổi chưa tới ngày, buổi rút ngắn do gia sư (theo quyết định của bạn), báo cáo một khoảng ngày, báo cáo sai tham số.

```shell
$ curl.exe -X POST "http://localhost:8080/api/sessions/10/complete" -H "Content-Type: application/json" -d '{"pointsUsed":40}'
$ curl.exe -X POST "http://localhost:8080/api/sessions/3/complete" -H "Content-Type: application/json" -d '{}'
$ curl.exe -X POST "http://localhost:8080/api/sessions" -H "Content-Type: application/json" -d '{"tutorId":6,"studentId":4,"sessionDate":"2026-12-23","startTime":"08:00","hours":1}'
$ curl.exe -X POST "http://localhost:8080/api/sessions/23/confirm"
$ curl.exe -X POST "http://localhost:8080/api/sessions/23/complete" -H "Content-Type: application/json" -d '{"pointsUsed":67}'
$ curl.exe -X POST "http://localhost:8080/api/sessions/23/complete" -H "Content-Type: application/json" -d '{"pointsUsed":66}'
$ curl.exe -X POST "http://localhost:8080/api/sessions/2/confirm"
$ curl.exe -X POST "http://localhost:8080/api/sessions/2/complete" -H "Content-Type: application/json" -d '{"pointsUsed":47}'
$ curl.exe -X POST "http://localhost:8080/api/sessions/2/complete" -H "Content-Type: application/json" -d '{"pointsUsed":-1}'
$ curl.exe -X POST "http://localhost:8080/api/sessions/2/complete" -H "Content-Type: application/json" -d '{"pointsUsed":"abc"}'
$ curl.exe -X POST "http://localhost:8080/api/sessions/2/complete" -H "Content-Type: application/json" -d '{"pointsUsed":1.5}'
$ curl.exe -X POST "http://localhost:8080/api/sessions/6/complete" -H "Content-Type: application/json" -d '{}'
$ curl.exe -X POST "http://localhost:8080/api/sessions/18/complete" -H "Content-Type: application/json" -d '{}'
$ curl.exe -X POST "http://localhost:8080/api/sessions/999/complete" -H "Content-Type: application/json" -d '{}'
$ curl.exe -X POST "http://localhost:8080/api/sessions/10/extensions" -H "Content-Type: application/json" -d '{"extraHours":1}'
$ curl.exe -X POST "http://localhost:8080/api/sessions/10/confirm"
### Rut ngan do gia su (#1 dat 09:00-11:00, gia su ve luc 10:00)
$ curl.exe -X POST "http://localhost:8080/api/sessions/1/complete" -H "Content-Type: application/json" -d '{"taughtHours":3}'
$ curl.exe -X POST "http://localhost:8080/api/sessions/1/complete" -H "Content-Type: application/json" -d '{"taughtHours":0}'
$ curl.exe -X POST "http://localhost:8080/api/sessions/1/complete" -H "Content-Type: application/json" -d '{"taughtHours":1,"pointsUsed":61}'
$ curl.exe -X POST "http://localhost:8080/api/sessions/1/complete" -H "Content-Type: application/json" -d '{"taughtHours":1,"pointsUsed":0}'
$ curl.exe -X GET "http://localhost:8080/api/students"
### Bao cao
$ curl.exe -X GET "http://localhost:8080/api/reports/sessions?from=2026-12-12&to=2026-12-21"
$ curl.exe -X GET "http://localhost:8080/api/reports/sessions?from=2026-12-01&to=2026-12-31"
$ curl.exe -X GET "http://localhost:8080/api/reports/sessions?from=2026-12-01&to=2026-12-01"
$ curl.exe -X GET "http://localhost:8080/api/reports/sessions?from=2026-12-31&to=2026-12-01"
$ curl.exe -X GET "http://localhost:8080/api/reports/sessions?from=2026-12-01"
$ curl.exe -X GET "http://localhost:8080/api/reports/sessions?from=2026-02-30&to=2026-12-31"
$ curl.exe -X GET "http://localhost:8080/api/reports/sessions?from=abc&to=2026-12-31"
### Chuc nang co san van dung (dat buoi, chan gia su trung ngay, loc trang thai)
$ curl.exe -X POST "http://localhost:8080/api/sessions" -H "Content-Type: application/json" -d '{"tutorId":1,"studentId":2,"sessionDate":"2026-12-23","startTime":"14:00","hours":1}'
$ curl.exe -X POST "http://localhost:8080/api/sessions" -H "Content-Type: application/json" -d '{"tutorId":2,"studentId":3,"sessionDate":"2026-12-31","startTime":"14:00","hours":2}'
$ curl.exe -X GET "http://localhost:8080/api/sessions?status=CANCELLED"
```

```text
$ curl.exe -X POST "http://localhost:8080/api/sessions/10/complete" -H "Content-Type: application/json" -d '{"pointsUsed":40}'
HTTP 200  {"studentPoints":46,"session":"#10 2026-12-22 18:00-20:00 2h student=2 COMPLETED price=500000 extCount=0 extFee=0 pointsUsed=40 paid=460000 earned=46 completedDate=2026-12-23"}

$ curl.exe -X POST "http://localhost:8080/api/sessions/3/complete" -H "Content-Type: application/json" -d '{}'
HTTP 200  {"studentPoints":25,"session":"#3 2026-12-23 09:00-10:00 1h student=3 COMPLETED price=250000 extCount=0 extFee=0 pointsUsed=0 paid=250000 earned=25 completedDate=2026-12-23"}

$ curl.exe -X POST "http://localhost:8080/api/sessions" -H "Content-Type: application/json" -d '{"tutorId":6,"studentId":4,"sessionDate":"2026-12-23","startTime":"08:00","hours":1}'
HTTP 201  {"session":"#23 2026-12-23 08:00-09:00 1h student=4 PENDING price=220000 extCount=0 extFee=0"}

$ curl.exe -X POST "http://localhost:8080/api/sessions/23/confirm"
HTTP 200  {"session":"#23 2026-12-23 08:00-09:00 1h student=4 CONFIRMED price=220000 extCount=0 extFee=0"}

$ curl.exe -X POST "http://localhost:8080/api/sessions/23/complete" -H "Content-Type: application/json" -d '{"pointsUsed":67}'
HTTP 409  {"error":"Points can pay at most 30% of the total (max 66 points)"}

$ curl.exe -X POST "http://localhost:8080/api/sessions/23/complete" -H "Content-Type: application/json" -d '{"pointsUsed":66}'
HTTP 200  {"studentPoints":249,"session":"#23 2026-12-23 08:00-09:00 1h student=4 COMPLETED price=220000 extCount=0 extFee=0 pointsUsed=66 paid=154000 earned=15 completedDate=2026-12-23"}

$ curl.exe -X POST "http://localhost:8080/api/sessions/2/confirm"
HTTP 200  {"session":"#2 2026-12-23 18:00-21:00 3h student=2 CONFIRMED price=360000 extCount=1 extFee=270000"}

$ curl.exe -X POST "http://localhost:8080/api/sessions/2/complete" -H "Content-Type: application/json" -d '{"pointsUsed":47}'
HTTP 409  {"error":"Student only has 46 points"}

$ curl.exe -X POST "http://localhost:8080/api/sessions/2/complete" -H "Content-Type: application/json" -d '{"pointsUsed":-1}'
HTTP 400  {"error":"pointsUsed must be a whole number >= 0"}

$ curl.exe -X POST "http://localhost:8080/api/sessions/2/complete" -H "Content-Type: application/json" -d '{"pointsUsed":"abc"}'
HTTP 400  {"error":"pointsUsed must be a whole number"}

$ curl.exe -X POST "http://localhost:8080/api/sessions/2/complete" -H "Content-Type: application/json" -d '{"pointsUsed":1.5}'
HTTP 400  {"error":"pointsUsed must be a whole number"}

$ curl.exe -X POST "http://localhost:8080/api/sessions/6/complete" -H "Content-Type: application/json" -d '{}'
HTTP 409  {"error":"The session date has not come yet"}

$ curl.exe -X POST "http://localhost:8080/api/sessions/18/complete" -H "Content-Type: application/json" -d '{}'
HTTP 409  {"error":"Only CONFIRMED sessions can be completed"}

$ curl.exe -X POST "http://localhost:8080/api/sessions/999/complete" -H "Content-Type: application/json" -d '{}'
HTTP 404  {"error":"Session not found"}

$ curl.exe -X POST "http://localhost:8080/api/sessions/10/extensions" -H "Content-Type: application/json" -d '{"extraHours":1}'
HTTP 409  {"error":"Only PENDING or CONFIRMED sessions can get extra hours"}

$ curl.exe -X POST "http://localhost:8080/api/sessions/10/confirm"
HTTP 409  {"error":"Only PENDING sessions can be confirmed"}

### Rut ngan do gia su (#1 dat 09:00-11:00, gia su ve luc 10:00)
$ curl.exe -X POST "http://localhost:8080/api/sessions/1/complete" -H "Content-Type: application/json" -d '{"taughtHours":3}'
HTTP 400  {"error":"taughtHours must be between 1 and 2"}

$ curl.exe -X POST "http://localhost:8080/api/sessions/1/complete" -H "Content-Type: application/json" -d '{"taughtHours":0}'
HTTP 400  {"error":"taughtHours must be between 1 and 2"}

$ curl.exe -X POST "http://localhost:8080/api/sessions/1/complete" -H "Content-Type: application/json" -d '{"taughtHours":1,"pointsUsed":61}'
HTTP 409  {"error":"Points can pay at most 30% of the total (max 60 points)"}

$ curl.exe -X POST "http://localhost:8080/api/sessions/1/complete" -H "Content-Type: application/json" -d '{"taughtHours":1,"pointsUsed":0}'
HTTP 200  {"studentPoints":140,"session":"#1 2026-12-23 09:00-11:00 2h student=1 COMPLETED price=400000 extCount=0 extFee=0 pointsUsed=0 paid=200000 earned=20 completedDate=2026-12-23 taughtHours=1"}

$ curl.exe -X GET "http://localhost:8080/api/students"
HTTP 200  
  student 1 Nguyen Gia Huy points=140
  student 2 Tran Minh Chau points=46
  student 3 Le Bao Anh points=25
  student 4 Pham Quoc Khanh points=249

### Bao cao
$ curl.exe -X GET "http://localhost:8080/api/reports/sessions?from=2026-12-12&to=2026-12-21"
HTTP 200  {"from":"2026-12-12","to":"2026-12-21","completedCount":6,"cancelledCount":2,"cancellationRate":25,"revenue":2470000}

$ curl.exe -X GET "http://localhost:8080/api/reports/sessions?from=2026-12-01&to=2026-12-31"
HTTP 200  {"from":"2026-12-01","to":"2026-12-31","completedCount":10,"cancelledCount":3,"cancellationRate":23,"revenue":3534000}

$ curl.exe -X GET "http://localhost:8080/api/reports/sessions?from=2026-12-01&to=2026-12-01"
HTTP 200  {"from":"2026-12-01","to":"2026-12-01","completedCount":0,"cancelledCount":0,"cancellationRate":0,"revenue":0}

$ curl.exe -X GET "http://localhost:8080/api/reports/sessions?from=2026-12-31&to=2026-12-01"
HTTP 400  {"error":"from must not be after to"}

$ curl.exe -X GET "http://localhost:8080/api/reports/sessions?from=2026-12-01"
HTTP 400  {"error":"to must be a valid YYYY-MM-DD date"}

$ curl.exe -X GET "http://localhost:8080/api/reports/sessions?from=2026-02-30&to=2026-12-31"
HTTP 400  {"error":"from is not a valid calendar date"}

$ curl.exe -X GET "http://localhost:8080/api/reports/sessions?from=abc&to=2026-12-31"
HTTP 400  {"error":"from must be a valid YYYY-MM-DD date"}

### Chuc nang co san van dung (dat buoi, chan gia su trung ngay, loc trang thai)
$ curl.exe -X POST "http://localhost:8080/api/sessions" -H "Content-Type: application/json" -d '{"tutorId":1,"studentId":2,"sessionDate":"2026-12-23","startTime":"14:00","hours":1}'
HTTP 409  {"error":"Tutor already has a session on this date"}

$ curl.exe -X POST "http://localhost:8080/api/sessions" -H "Content-Type: application/json" -d '{"tutorId":2,"studentId":3,"sessionDate":"2026-12-31","startTime":"14:00","hours":2}'
HTTP 201  {"session":"#24 2026-12-31 14:00-16:00 2h student=3 PENDING price=320000 extCount=0 extFee=0"}

$ curl.exe -X GET "http://localhost:8080/api/sessions?status=CANCELLED"
HTTP 200  (3 sessions)
  #9 2026-12-25 08:00-10:00 2h student=1 CANCELLED price=320000 extCount=0 extFee=0
  #14 2026-12-17 17:00-19:00 2h student=1 CANCELLED price=360000 extCount=0 extFee=0
  #16 2026-12-15 10:00-12:00 2h student=4 CANCELLED price=500000 extCount=0 extFee=0
```

Thao tác trên giao diện: bấm "Hoàn thành" ở #3, nhập Điểm dùng 100 → banner lỗi "Student only has 0 points"; nhập 0 → "Buổi #3 hoàn thành: dùng 0 điểm, thực trả 500.000 VND, được 50 điểm. Học viên còn 50 điểm."; báo cáo 2026-12-01 → 2026-12-31, bấm "Xem báo cáo" → Buổi hoàn thành 7, Buổi huỷ 3, Tỷ lệ huỷ 30%, Doanh thu 2.970.000 VND (6 buổi COMPLETED sẵn có 2.470.000 + #3 500.000). Console: không có lỗi JavaScript; chỉ có dòng log mạng của trình duyệt cho ca 409 cố ý ở trên.

---

## 5. Phản biện mã agent – mục 4.4 (`sample-agent.diff`)

| STT | Đoạn mã lỗi | Hậu quả khi chạy thật (ví dụ bằng dữ liệu mẫu) | Cách sửa đúng |
|---|---|---|---|
| 1 | `confirmSession`: chỉ kiểm tra ngày rồi `session.setStatus(SessionStatus.CONFIRMED)` – **thiếu kiểm tra `status == PENDING`** | Xác nhận được buổi đã huỷ / đã học xong. VD `POST /api/sessions/9/confirm` (#9 CANCELLED, ngày 2026-12-25 chưa qua) → 200, #9 thành CONFIRMED thay vì 409; buổi huỷ "sống lại", bị tính lại vào hạn mức tuần của học viên 1 (6 + 2 = 8 > 6) và chặn gia sư 2 ngày 25. | Thêm trước khi đổi trạng thái: `if (session.getStatus() != SessionStatus.PENDING) throw new ApiException(HttpStatus.CONFLICT, "Only PENDING sessions can be confirmed");` |
| 2 | `calculateExtraHoursFee`: `fee += hourlyRate * (ratePercentFor(hourStart) / 100);` – **chia số nguyên** `150 / 100 = 1` | Giờ thêm từ 18:00 bị tính 100% thay vì 150%. VD #8 (15:00–17:00, 180.000) thêm 2 giờ → phí 180.000 + 180.000 = **360.000** thay vì 450.000; #2 (18:00–20:00) thêm 1 giờ → 180.000 thay vì 270.000. extensionFee và lịch sử lưu sai, trung tâm thu thiếu. | Nhân trước rồi chia: `fee += hourlyRate * ratePercentFor(hourStart) / 100;` |
| 3 | `extendSession`: `if (!newEndTime.isBefore(CLOSING_TIME)) throw ... CONFLICT` | Chặn cả trường hợp kết thúc **đúng 21:00** (đề cho phép). VD #2 (18:00–20:00) thêm 1 giờ → kết thúc 21:00 → bị 409 "The session must end by 21:00" thay vì 200 với phí 270.000. | Chỉ chặn khi sau 21:00: `if (newEndTime.isAfter(CLOSING_TIME))`; an toàn hơn là so số giờ nguyên `startHour + hours + extraHours > 21` để `LocalTime.plusHours` không quay vòng qua 0h. |

---

## 6. Git, phạm vi sửa và build (mục 4.5)

Dán kết quả `git log --oneline`, `git diff --stat <commit đầu> HEAD`, `git status` và `npm run build` (trong `frontend/`). Ghi 1–2 câu nhận xét: có tệp nào bị sửa ngoài phạm vi không.

```text
$ git log --oneline
ba4a25f docs(submission): real run evidence for 4.1-4.3 and review of sample-agent.diff
09524c1 feat(ui): student filter, confirm/extend/complete actions, extension history, report card
479fa4f feat(4.1-4.3): student filter, confirm, extra hours with history, complete with points, report API
5b94c42 fix(4.1): sort sessions by date desc, start time asc, id asc; 400 on bad path ids
d88a8d1 docs: add agent conventions, spec and step plan
b48559a chore: initial starter-kit (unmodified)

$ git diff --stat b48559a HEAD
 AGENTS.md                                          |  46 +++
 docs/PLAN.md                                       |  16 +
 docs/SPEC.md                                       | 114 +++++++
 submission.md                                      | 337 ++++++++++++++++++++-
 .../com/tutorhub/controller/ReportController.java  |  25 ++
 .../com/tutorhub/controller/SessionController.java |  32 +-
 .../tutorhub/exception/GlobalExceptionHandler.java |   8 +
 .../java/com/tutorhub/model/SessionExtension.java  |  56 ++++
 .../java/com/tutorhub/model/TutoringSession.java   |   7 +
 .../repository/SessionExtensionRepository.java     |   9 +
 .../repository/TutoringSessionRepository.java      |   4 +-
 .../java/com/tutorhub/service/ReportService.java   |  61 ++++
 .../java/com/tutorhub/service/RequestValues.java   |  25 ++
 .../java/com/tutorhub/service/SessionService.java  | 182 ++++++++++-
 tutorhub-sessions/frontend/src/App.jsx             | 284 ++++++++++++++++-
 tutorhub-sessions/frontend/src/api/sessionsApi.js  |  40 ++-
 tutorhub-sessions/frontend/src/styles.css          |  10 +
 17 files changed, 1214 insertions(+), 42 deletions(-)

$ git status
On branch main
nothing to commit, working tree clean

$ npm run build   (trong tutorhub-sessions/frontend)

> tutorhub-frontend@1.0.0 build
> vite build

vite v5.4.21 building for production...
transforming...
✓ 32 modules transformed.
rendering chunks...
computing gzip size...
dist/index.html                   0.42 kB │ gzip:  0.29 kB
dist/assets/index-CkExK91u.css    1.48 kB │ gzip:  0.63 kB
dist/assets/index-DD24hMAK.js   153.13 kB │ gzip: 49.11 kB
✓ built in 433ms

$ git ls-files | grep -E "(^|/)\.env$|node_modules|/build/|\.gradle/"
(không có tệp nào)
```

Nhận xét phạm vi: chỉ sửa trong `tutorhub-sessions/backend/src`, `tutorhub-sessions/frontend/src` và tài liệu (`AGENTS.md`, `docs/`, `submission.md`), đúng phạm vi ghi trong AGENTS.md. Không sửa `init.sql`, `.env`, `sample-agent.diff`, `build.gradle`, `package.json`; không thêm thư viện. Kết quả trên chụp trước commit cuối cùng (commit này chỉ thêm mục 6 vào `submission.md`).

