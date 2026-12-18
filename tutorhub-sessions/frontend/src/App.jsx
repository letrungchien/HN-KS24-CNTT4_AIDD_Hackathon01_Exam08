import { Fragment, useEffect, useState } from "react";
import {
  completeSession,
  confirmSession,
  createSession,
  extendSession,
  fetchExtensions,
  fetchHealth,
  fetchSessionReport,
  fetchSessions,
  fetchStudents,
  fetchTutors,
} from "./api/sessionsApi";

const INITIAL_FORM = {
  tutorId: "1",
  studentId: "1",
  sessionDate: "2026-12-29",
  startTime: "10:00",
  hours: "1",
};

const STATUS_LABELS = {
  PENDING: "Chờ xác nhận",
  CONFIRMED: "Đã xác nhận",
  COMPLETED: "Đã học xong",
  CANCELLED: "Đã huỷ",
};

const money = (value) => `${Number(value || 0).toLocaleString("vi-VN")} VND`;

/** Sends a typed number as a number and an empty box as "not given" (backend validates the rest). */
const optionalNumber = (raw) => {
  const text = String(raw ?? "").trim();
  if (text === "") return undefined;
  return /^-?\d+$/.test(text) ? Number(text) : text;
};

function monthRange(isoDate) {
  const [year, month] = isoDate.split("-").map(Number);
  const lastDay = new Date(Date.UTC(year, month, 0)).getUTCDate();
  const mm = String(month).padStart(2, "0");
  return { from: `${year}-${mm}-01`, to: `${year}-${mm}-${String(lastDay).padStart(2, "0")}` };
}

export default function App() {
  const [today, setToday] = useState("...");
  const [tutors, setTutors] = useState([]);
  const [students, setStudents] = useState([]);
  const [sessions, setSessions] = useState([]);
  const [form, setForm] = useState(INITIAL_FORM);
  const [filters, setFilters] = useState({ status: "", studentId: "" });
  const [banner, setBanner] = useState(null);
  // Which row shows an extra panel: { id, mode: "extend" | "complete" | "history" }
  const [panel, setPanel] = useState(null);
  const [extraHours, setExtraHours] = useState("1");
  const [completeForm, setCompleteForm] = useState({ pointsUsed: "", taughtHours: "" });
  const [history, setHistory] = useState([]);
  const [reportRange, setReportRange] = useState({ from: "", to: "" });
  const [report, setReport] = useState(null);

  async function refreshList(nextFilters = filters) {
    try {
      const [healthData, sessionsData] = await Promise.all([fetchHealth(), fetchSessions(nextFilters)]);
      setToday(healthData.today);
      setSessions(sessionsData.sessions);
      setReportRange((range) => (range.from ? range : monthRange(healthData.today)));
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  async function refreshStudents() {
    const studentsData = await fetchStudents();
    setStudents(studentsData.students);
  }

  useEffect(() => {
    refreshList();
    Promise.all([fetchTutors(), fetchStudents()])
      .then(([tutorsData, studentsData]) => {
        setTutors(tutorsData.tutors);
        setStudents(studentsData.students);
      })
      .catch((err) => setBanner({ type: "err", text: err.message }));
  }, []);

  async function handleCreate(event) {
    event.preventDefault();
    try {
      const data = await createSession({
        ...form,
        tutorId: Number(form.tutorId),
        studentId: Number(form.studentId),
        hours: Number(form.hours),
      });
      setBanner({ type: "ok", text: `Đã đặt buổi #${data.session.id}` });
      setForm(INITIAL_FORM);
      await refreshList();
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  function changeFilter(field, value) {
    const next = { ...filters, [field]: value };
    setFilters(next);
    refreshList(next);
  }

  async function handleConfirm(session) {
    try {
      await confirmSession(session.id);
      setBanner({ type: "ok", text: `Đã xác nhận buổi #${session.id}` });
      await refreshList();
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  async function openHistory(session) {
    try {
      const data = await fetchExtensions(session.id);
      setHistory(data.history);
      setPanel({ id: session.id, mode: "history" });
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  function openPanel(session, mode) {
    if (panel && panel.id === session.id && panel.mode === mode) {
      setPanel(null);
      return;
    }
    setExtraHours("1");
    setCompleteForm({ pointsUsed: "", taughtHours: String(session.hours) });
    setPanel({ id: session.id, mode });
  }

  async function handleExtend(session) {
    try {
      const data = await extendSession(session.id, optionalNumber(extraHours));
      setBanner({
        type: "ok",
        text: `Đã thêm ${extraHours} giờ cho buổi #${session.id}, phí lần này ${money(data.fee)} (kết thúc ${data.session.endTime})`,
      });
      setHistory(data.history);
      setPanel({ id: session.id, mode: "history" });
      await refreshList();
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  async function handleComplete(session) {
    try {
      const data = await completeSession(session.id, {
        pointsUsed: optionalNumber(completeForm.pointsUsed),
        taughtHours: optionalNumber(completeForm.taughtHours),
      });
      const done = data.session;
      setBanner({
        type: "ok",
        text: `Buổi #${done.id} hoàn thành: dùng ${done.pointsUsed} điểm, thực trả ${money(done.paidAmount)}, được ${done.pointsEarned} điểm. Học viên còn ${data.studentPoints} điểm.`,
      });
      setPanel(null);
      await Promise.all([refreshList(), refreshStudents()]);
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  async function handleReport(event) {
    event.preventDefault();
    try {
      setReport(await fetchSessionReport(reportRange));
    } catch (err) {
      setReport(null);
      setBanner({ type: "err", text: err.message });
    }
  }

  function renderPanel(session) {
    if (!panel || panel.id !== session.id) return null;
    if (panel.mode === "extend") {
      return (
        <div className="inline-form">
          <label>
            Số giờ thêm{" "}
            <select value={extraHours} onChange={(e) => setExtraHours(e.target.value)}>
              <option value="1">1</option>
              <option value="2">2</option>
            </select>
          </label>
          <button type="button" onClick={() => handleExtend(session)}>Lưu thêm giờ</button>
          <span className="hint">
            Nối tiếp sau {session.endTime}. Giờ bắt đầu trước 18:00 tính 100%, từ 18:00 tính 150% giá giờ. Đã thêm {session.extensionCount}/2 lần.
          </span>
        </div>
      );
    }
    if (panel.mode === "complete") {
      const student = students.find((s) => s.id === session.student?.id);
      return (
        <div className="inline-form">
          <label>
            Điểm dùng{" "}
            <input
              value={completeForm.pointsUsed}
              placeholder="0"
              onChange={(e) => setCompleteForm({ ...completeForm, pointsUsed: e.target.value })}
            />
          </label>
          <label>
            Số giờ thực dạy{" "}
            <input
              value={completeForm.taughtHours}
              onChange={(e) => setCompleteForm({ ...completeForm, taughtHours: e.target.value })}
            />
          </label>
          <button type="button" onClick={() => handleComplete(session)}>Lưu hoàn thành</button>
          <span className="hint">
            Tổng {money(session.price + session.extensionFee)} · học viên có {student ? student.points : "?"} điểm · điểm trả tối đa 30% tổng tiền.
            Gia sư dạy thiếu giờ: nhập số giờ thực dạy, học viên trả theo tỷ lệ giờ dạy.
          </span>
        </div>
      );
    }
    return (
      <div>
        <strong>Lịch sử thêm giờ buổi #{session.id}</strong>
        {history.length === 0 ? (
          <div className="hint">Chưa có lần thêm giờ nào được ghi.</div>
        ) : (
          <table className="history-table">
            <thead>
              <tr><th>Lần</th><th>Kết thúc cũ</th><th>Kết thúc mới</th><th>Giờ thêm</th><th>Phí</th><th>Ngày thực hiện</th></tr>
            </thead>
            <tbody>
              {history.map((item, index) => (
                <tr key={item.id}>
                  <td>{index + 1}</td>
                  <td>{item.oldEndTime}</td>
                  <td>{item.newEndTime}</td>
                  <td>{item.extraHours}</td>
                  <td>{money(item.fee)}</td>
                  <td>{item.createdDate}</td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>
    );
  }

  return (
    <div>
      <h1>TutorHub</h1>
      <div className="meta">Quản lý buổi học gia sư · Ngày hệ thống: {today}</div>

      {banner && <div className={`banner ${banner.type}`}>{banner.text}</div>}

      <div className="card">
        <h3>Đặt buổi học</h3>
        <form className="form-grid" onSubmit={handleCreate}>
          <select value={form.tutorId} onChange={(e) => setForm({ ...form, tutorId: e.target.value })}>
            {tutors.map((tutor) => (
              <option key={tutor.id} value={tutor.id}>
                {tutor.name} - {tutor.subject} ({money(tutor.hourlyRate)}/giờ)
              </option>
            ))}
          </select>
          <select value={form.studentId} onChange={(e) => setForm({ ...form, studentId: e.target.value })}>
            {students.map((student) => (
              <option key={student.id} value={student.id}>{student.name}</option>
            ))}
          </select>
          <span />
          <label>
            Ngày học <input type="date" value={form.sessionDate} onChange={(e) => setForm({ ...form, sessionDate: e.target.value })} />
          </label>
          <label>
            Giờ bắt đầu <input value={form.startTime} onChange={(e) => setForm({ ...form, startTime: e.target.value })} />
          </label>
          <label>
            Số giờ{" "}
            <select value={form.hours} onChange={(e) => setForm({ ...form, hours: e.target.value })}>
              <option value="1">1</option>
              <option value="2">2</option>
              <option value="3">3</option>
            </select>
          </label>
          <button type="submit">Đặt buổi</button>
        </form>
      </div>

      <div className="card">
        <div className="filter-row">
          <select value={filters.status} onChange={(e) => changeFilter("status", e.target.value)}>
            <option value="">Tất cả trạng thái</option>
            {Object.entries(STATUS_LABELS).map(([value, label]) => (
              <option key={value} value={value}>{label}</option>
            ))}
          </select>
          <select value={filters.studentId} onChange={(e) => changeFilter("studentId", e.target.value)}>
            <option value="">Tất cả học viên</option>
            {students.map((student) => (
              <option key={student.id} value={student.id}>
                {student.name} ({student.points} điểm)
              </option>
            ))}
          </select>
        </div>
        <table>
          <thead>
            <tr>
              <th>ID</th><th>Gia sư</th><th>Học viên</th><th>Ngày học</th><th>Giờ</th><th>Tiền</th><th>Trạng thái</th><th>Thao tác</th>
            </tr>
          </thead>
          <tbody>
            {sessions.map((session) => {
              const open = (mode) => panel && panel.id === session.id && panel.mode === mode;
              const canExtend = session.status === "PENDING" || session.status === "CONFIRMED";
              return (
                <Fragment key={session.id}>
                  <tr>
                    <td>{session.id}</td>
                    <td>{session.tutor?.name}</td>
                    <td>{session.student?.name}</td>
                    <td>{session.sessionDate}</td>
                    <td>
                      {session.startTime} – {session.endTime} ({session.hours} giờ)
                      {session.extensionCount > 0 && <div className="hint">thêm giờ {session.extensionCount} lần</div>}
                      {session.taughtHours && <div className="hint">thực dạy {session.taughtHours} giờ</div>}
                    </td>
                    <td>
                      {money(session.status === "COMPLETED" ? session.paidAmount : session.price + session.extensionFee)}
                      {session.extensionFee > 0 && <div className="hint">phí thêm giờ {money(session.extensionFee)}</div>}
                    </td>
                    <td>{STATUS_LABELS[session.status] || session.status}</td>
                    <td className="actions">
                      {session.status === "PENDING" && (
                        <button type="button" onClick={() => handleConfirm(session)}>Xác nhận</button>
                      )}
                      {canExtend && (
                        <button type="button" className={open("extend") ? "secondary" : ""} onClick={() => openPanel(session, "extend")}>
                          Thêm giờ
                        </button>
                      )}
                      {session.status === "CONFIRMED" && (
                        <button type="button" className={open("complete") ? "secondary" : ""} onClick={() => openPanel(session, "complete")}>
                          Hoàn thành
                        </button>
                      )}
                      <button
                        type="button"
                        className="secondary"
                        onClick={() => (open("history") ? setPanel(null) : openHistory(session))}
                      >
                        Lịch sử
                      </button>
                    </td>
                  </tr>
                  {panel && panel.id === session.id && (
                    <tr className="detail-row">
                      <td colSpan={8}>{renderPanel(session)}</td>
                    </tr>
                  )}
                </Fragment>
              );
            })}
          </tbody>
        </table>
      </div>

      <div className="card">
        <h3>Báo cáo buổi học</h3>
        <form className="inline-form" onSubmit={handleReport}>
          <label>
            Từ ngày <input type="date" value={reportRange.from} onChange={(e) => setReportRange({ ...reportRange, from: e.target.value })} />
          </label>
          <label>
            Đến ngày <input type="date" value={reportRange.to} onChange={(e) => setReportRange({ ...reportRange, to: e.target.value })} />
          </label>
          <button type="submit">Xem báo cáo</button>
        </form>
        {report && (
          <div className="report-grid">
            <div>Buổi hoàn thành<strong>{report.completedCount}</strong></div>
            <div>Buổi huỷ<strong>{report.cancelledCount}</strong></div>
            <div>Tỷ lệ huỷ<strong>{report.cancellationRate}%</strong></div>
            <div>Doanh thu<strong>{money(report.revenue)}</strong></div>
          </div>
        )}
      </div>
    </div>
  );
}
