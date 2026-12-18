# SPEC – TutorHub sessions (Đề 08)

TODAY = giá trị `TUTORHUB_TODAY` (mặc định 2026-12-23), lấy qua `SessionService.getToday()`.
Mọi lỗi trả `{ "error": "..." }`. 400 = dữ liệu sai, 404 = không tìm thấy, 409 = vi phạm trạng thái/quy tắc.
Thứ tự kiểm tra chung cho thao tác trên một buổi: **dữ liệu đầu vào (400) → buổi tồn tại (404) → trạng thái / ngày / quy tắc (409)**.

## API

| Mục | Method & path | Body / query | Phản hồi 200 |
|---|---|---|---|
| 4.1 | `GET /api/sessions` | `status?`, `studentId?` | `{ sessions: [...] }` |
| 4.1 | `POST /api/sessions/{id}/confirm` | – | `{ session }` |
| 4.2 | `POST /api/sessions/{id}/extensions` | `{ "extraHours": 1 }` | `{ session, fee, history: [...] }` |
| 4.2 | `GET /api/sessions/{id}/extensions` | – | `{ history: [...] }` |
| 4.3 | `POST /api/sessions/{id}/complete` | `{ "pointsUsed": 0, "taughtHours": 2 }` (cả hai không bắt buộc) | `{ session, studentPoints }` |
| 4.3 | `GET /api/reports/sessions` | `from`, `to` (YYYY-MM-DD) | `{ from, to, completedCount, cancelledCount, cancellationRate, revenue }` |

## Bảng mới

`session_extensions` (Hibernate tạo khi khởi động, chạy được với init.sql gốc):
`id BIGINT PK`, `session_id BIGINT NOT NULL` (FK logic tới `sessions.id`), `old_end_time TIME`, `new_end_time TIME`, `extra_hours INT`, `fee INT`, `created_date DATE` (= TODAY).

Cột mới `sessions.taught_hours INT NULL` (Hibernate thêm): số giờ gia sư thực dạy khi bị rút ngắn; `NULL` = dạy đủ.

---

## 4.1 Thứ tự, lọc theo học viên, xác nhận

**Thứ tự**: `ORDER BY session_date DESC, start_time ASC, id ASC`, áp dụng cả khi lọc (lọc trên danh sách đã sắp).

**Lọc `studentId`**:
- Rỗng/không gửi → không lọc. Kết hợp được với `status` (AND).
- Không khớp `^[1-9][0-9]{0,17}$` (VD `0`, `-1`, `abc`, `1.5`) → 400.
- Học viên không tồn tại → 404.

**Xác nhận** (`PENDING → CONFIRMED`):
- Buổi không tồn tại → 404. `status != PENDING` → 409. `sessionDate < TODAY` → 409. `sessionDate == TODAY` được.

Ca kiểm: ngày 2026-12-23 phải là #1 (09:00), #3 (09:00), #2 (18:00); `?studentId=3&status=PENDING`; `?studentId=abc` → 400; `?studentId=99` → 404; confirm #3 (hôm nay) → 200; confirm #19 (2026-12-20) → 409; confirm #1 (CONFIRMED) → 409; confirm #999 → 404.

## 4.2 Thêm giờ

Đầu vào `extraHours`: số nguyên 1 hoặc 2 (chấp nhận số JSON hoặc chuỗi chữ số). Thiếu, `null`, 0, 3, số lẻ `1.5`, chữ → 400. Body không phải JSON → 400.

Kiểm tra theo thứ tự (409 nếu vi phạm):
1. Buổi tồn tại (404).
2. `status ∈ {PENDING, CONFIRMED}`.
3. `sessionDate >= TODAY`.
4. `extensionCount < 2`.
5. Giờ kết thúc mới = giờ kết thúc cũ + extraHours, phải `<= 21:00` (tính bằng số giờ nguyên, không dùng `LocalTime.plusHours` để tránh quay vòng qua 0h).
6. Tổng giờ các buổi **không CANCELLED** của học viên trong tuần Thứ Hai–Chủ nhật chứa `sessionDate` (không tính lại chính buổi này) + `hours` hiện tại + extraHours `<= weeklyHourLimit`.

Không kiểm tra giới hạn 1–3 giờ khi thêm giờ (buổi được dài hơn 3 giờ).

**Phí**: với mỗi giờ thêm `h` bắt đầu lúc `oldEnd + i` (i = 0..extraHours-1): `< 18:00` → `hourlyRate`; `>= 18:00` → `hourlyRate * 150 / 100` (số nguyên).
Ví dụ: #8 (15:00–17:00, 180.000) thêm 2 → 180.000 + 270.000 = 450.000.

**Khi thành công** (một transaction): `hours += extraHours`, `extensionCount += 1`, `extensionFee += fee`, `price` giữ nguyên, ghi 1 dòng `session_extensions`.
Phản hồi `{ session, fee, history }` (history sắp theo id tăng).

Ca kiểm: #4 thêm 2 (14–16 → 18:00, 2 giờ trước 18h, 160.000×2 = 320.000); #8 thêm 2 (vắt mốc 18h = 450.000, thành 4 giờ > 3); #2 thêm 1 (18–20 → 21:00, 150% = 270.000, kết thúc đúng 21:00 được); #20 thêm 1 → 409 (sau 21:00); #5 thêm 1 → 409 (học viên 1 tuần này 6/6 giờ, #9 huỷ không tính); #7 thêm → 409 (đã 2 lần); `extraHours` 0/3/"abc"/thiếu → 400; #19 (đã qua) → 409; #11 (COMPLETED) → 409; #999 → 404.

## 4.3 Hoàn thành buổi, điểm thưởng

Đầu vào:
- `pointsUsed`: không gửi/`null` → 0; phải là số nguyên ≥ 0; âm, số lẻ, chữ → 400.
- `taughtHours` (quy tắc tự quyết, xem dưới): không gửi/`null` → dạy đủ; phải là số nguyên `1..hours`; khác → 400.

Kiểm tra: buổi tồn tại (404) → `status == CONFIRMED` (409) → `sessionDate <= TODAY` (409).

Tính toán (số nguyên):
- `total = price + extensionFee` (buổi bị rút ngắn: xem quy tắc tự quyết).
- `maxPoints = total * 30 / 100 / 1000` (phần nguyên). `pointsUsed > maxPoints` → 409.
- `pointsUsed > student.points` → 409.
- `paidAmount = total - pointsUsed * 1000`; `pointsEarned = paidAmount / 10000`.
- `student.points = points - pointsUsed + pointsEarned`.
- Lưu `pointsUsed, paidAmount, pointsEarned, status=COMPLETED, completedDate=TODAY` + điểm học viên trong một transaction.
- Phản hồi `{ session, studentPoints }`.

Sau COMPLETED: thêm giờ / xác nhận → 409 (do kiểm tra trạng thái ở trên).

Ca kiểm: #10 (500.000) dùng 40 điểm → paid 460.000, earned 46, học viên 2 còn 46; #6 không dùng điểm → paid 220.000, earned 22; dùng đúng tối đa; dùng quá 30% → 409; quá số điểm đang có → 409; `pointsUsed` -1/"abc" → 400; #5 (2026-12-26 > TODAY) → 409; #2 (PENDING) → 409; #999 → 404.

### Quy tắc tự quyết: buổi bị rút ngắn do gia sư

**Câu hỏi**: Gia sư dạy ít hơn số giờ đã đặt (VD #1 đặt 09:00–11:00, gia sư về lúc 10:00). Học viên trả bao nhiêu? Điểm thưởng tính thế nào? Nhân viên nhập ở đâu?

**Quyết định**:
1. Nhân viên nhập **"Số giờ thực dạy" (`taughtHours`)** ngay trong ô Hoàn thành buổi trên giao diện (API: trường `taughtHours` của `POST /api/sessions/{id}/complete`). Mặc định = `hours` (dạy đủ). Hợp lệ: số nguyên `1..hours`; `0` không hợp lệ (dạy 0 giờ là huỷ buổi – ngoài phạm vi) → 400.
2. **Học viên chỉ trả theo tỷ lệ giờ thực dạy**: `total = (price + extensionFee) * taughtHours / hours` (phần nguyên, VND). Gia sư bỏ về là lỗi phía trung tâm, học viên không trả cho giờ không được dạy.
3. **Điểm thưởng tính trên tiền thực trả** như buổi thường: trần 30% tính trên `total` đã giảm, `paidAmount = total - pointsUsed × 1000`, `pointsEarned = paidAmount / 10000`. Không cộng điểm "bồi thường" thêm (tránh tạo quy tắc tiền tệ mới).
4. Lưu `sessions.taught_hours = taughtHours` khi `taughtHours < hours` (NULL khi dạy đủ). Cột `hours` giữ nguyên số giờ đã đặt (không đổi hạn mức tuần đã xếp lịch).

**Lý do**: công bằng cho học viên, dễ giải thích ("trả theo giờ được dạy"), dùng lại toàn bộ quy tắc điểm hiện có, chỉ thêm một ô nhập; lưu lại số giờ thực dạy để đối soát.

**Ca kiểm**: #1 (CONFIRMED, hôm nay, 2 giờ, 400.000, học viên 1 có 120 điểm) hoàn thành với `taughtHours = 1`, `pointsUsed = 0` → `total = 200.000`, `paidAmount = 200.000`, `pointsEarned = 20`, học viên 1 còn 140 điểm, `taughtHours = 1` được lưu. Với `taughtHours = 3` hoặc `0` → 400. Trần điểm lúc này là 60 (`200.000×30%/1000`), dùng 61 → 409.

## 4.3 Báo cáo

`GET /api/reports/sessions?from=YYYY-MM-DD&to=YYYY-MM-DD`
- Thiếu `from`/`to`, sai định dạng, ngày không có thật (VD `2026-02-30`), `from > to` → 400. `from == to` được.
- Lấy buổi `from <= sessionDate <= to`, chỉ đếm `COMPLETED` và `CANCELLED`.
- `cancellationRate = round_half_up(cancelled × 100 / (completed + cancelled))`, 0 nếu không có buổi. Tính bằng số nguyên: `(cancelled*200 + n) / (2n)`.
- `revenue = Σ paidAmount` các buổi COMPLETED trong khoảng.

Ca kiểm: 2026-12-01 → 2026-12-31: 6 hoàn thành (#11,#12,#13,#15,#17,#22), 3 huỷ (#9,#14,#16), tỷ lệ = round(300/9 = 33,3) = 33, doanh thu = 300.000+610.000+500.000+320.000+440.000+300.000 = 2.470.000. `from` sau `to` → 400; thiếu `to` → 400.

## Phạm vi KHÔNG làm

- Không làm huỷ buổi, sửa/xoá buổi, hoàn tác thêm giờ, đăng nhập/phân quyền.
- Không đổi quy tắc đặt buổi có sẵn (POST /api/sessions), không đổi init.sql, không đổi TODAY.
- Không hoàn tiền/hoàn điểm cho buổi đã COMPLETED; không tính lại điểm khi sửa dữ liệu cũ.
- Không phân trang, không xuất file báo cáo.
- Rút ngắn do học viên về sớm: không giảm tiền (chỉ áp dụng khi lỗi do gia sư, nhân viên quyết định có nhập `taughtHours` hay không).
