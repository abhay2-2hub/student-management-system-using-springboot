import { apiFetch } from "../api.js";
import {
  esc,
  fmtDate,
  icon,
  leaveBadge,
  renderKpis,
  renderSkeleton,
  renderStackedBarList,
  toast,
} from "../ui.js";

export const STUDENT_NAV = [
  {
    group: "Academics",
    items: [
      { id: "overview", label: "Dashboard", icon: "dashboard" },
      { id: "attendance", label: "Attendance", icon: "clipboard" },
      { id: "results", label: "Results", icon: "award" },
    ],
  },
  {
    group: "Requests",
    items: [
      { id: "leaves", label: "Leave Requests", icon: "calendar" },
      { id: "feedback", label: "Feedback to HOD", icon: "mail" },
    ],
  },
];

export async function renderStudentPage(page, container) {
  switch (page) {
    case "attendance":
      return renderAttendance(container);
    case "results":
      return renderResults(container);
    case "leaves":
      return renderLeaves(container);
    case "feedback":
      return renderFeedback(container);
    case "overview":
    default:
      return renderOverview(container);
  }
}

async function renderOverview(container) {
  container.innerHTML = `<div class="panel"><div class="panel-body">${renderSkeleton(4)}</div></div>`;
  const data = await apiFetch("/student/dashboard/");
  const c = data.counts;
  const pct = c.total_attendance ? `${Math.round((c.present / c.total_attendance) * 100)}%` : "—";

  container.innerHTML = `
    ${renderKpis([
      { label: "Course", value: data.course_name, note: data.session_label, icon: "book" },
      { label: "Attendance Rate", value: pct, note: `${c.present} of ${c.total_attendance} classes`, icon: "activity" },
      { label: "Present", value: c.present, icon: "checkSquare" },
      { label: "Absent", value: c.absent, icon: "calendar" },
      { label: "Subjects", value: c.subjects, icon: "layers" },
    ])}

    <div class="panel">
      <div class="panel-head">
        <h2 class="panel-title">Attendance by Subject</h2>
        <span class="muted mono">Present / Total</span>
      </div>
      <div class="panel-body">
        ${renderStackedBarList(
          data.subject_attendance.map((s) => ({
            label: s.subject_name,
            a: s.present,
            b: s.absent,
          })),
          "Present",
          "Absent"
        )}
      </div>
    </div>
  `;
}

async function renderAttendance(container) {
  const subjectsRes = await apiFetch("/student/subjects/");
  const subjects = subjectsRes.items;

  container.innerHTML = `
    <div class="panel">
      <div class="panel-head"><h2 class="panel-title">Attendance Log</h2></div>
      <div class="panel-body">
        <form id="stu-att-filter" class="form-grid" style="grid-template-columns: repeat(auto-fit, minmax(170px, 1fr)); align-items: end;">
          <div class="field" style="margin-bottom:0;">
            <label>Subject</label>
            <select class="select" name="subject_id">
              <option value="">All Subjects</option>
              ${subjects.map((s) => `<option value="${s.id}">${esc(s.subject_name)}</option>`).join("")}
            </select>
          </div>
          <div class="field" style="margin-bottom:0;">
            <label>From</label>
            <input class="input" type="date" name="start_date" />
          </div>
          <div class="field" style="margin-bottom:0;">
            <label>To</label>
            <input class="input" type="date" name="end_date" />
          </div>
          <div>
            <button class="btn btn-primary btn-icon" type="submit">${icon("search")}<span>Filter</span></button>
          </div>
        </form>
      </div>
      <div class="table-wrap" id="stu-att-table"></div>
    </div>
  `;

  async function loadRows(params = "") {
    try {
      const res = await apiFetch(`/student/attendance/${params}`);
      const target = container.querySelector("#stu-att-table");
      target.innerHTML = `
        <table>
          <thead><tr><th>Date</th><th>Subject</th><th>Status</th></tr></thead>
          <tbody>
            ${
              res.items.length
                ? res.items
                    .map(
                      (r) => `
                <tr>
                  <td class="mono">${esc(r.attendance_date)}</td>
                  <td>${esc(r.subject_name)}</td>
                  <td>${r.status ? `<span class="badge badge-ok">Present</span>` : `<span class="badge badge-danger">Absent</span>`}</td>
                </tr>`
                    )
                    .join("")
                : `<tr><td colspan="3" class="empty-state">No attendance records match this filter.</td></tr>`
            }
          </tbody>
        </table>
      `;
    } catch (err) {
      toast(err.message, true);
    }
  }

  container.querySelector("#stu-att-filter").addEventListener("submit", (e) => {
    e.preventDefault();
    const fd = new FormData(e.target);
    const qs = new URLSearchParams();
    if (fd.get("subject_id")) qs.set("subject_id", fd.get("subject_id"));
    if (fd.get("start_date") && fd.get("end_date")) {
      qs.set("start_date", fd.get("start_date"));
      qs.set("end_date", fd.get("end_date"));
    }
    const query = qs.toString();
    loadRows(query ? `?${query}` : "");
  });

  await loadRows();
}

async function renderResults(container) {
  const res = await apiFetch("/student/results/");
  const items = res.items;

  const passedCount = items.filter((r) => r.passed).length;
  const failedCount = items.length - passedCount;
  const passRate = items.length ? `${Math.round((passedCount / items.length) * 100)}%` : "—";
  const avgTotal = items.length
    ? (items.reduce((sum, r) => sum + Number(r.total_marks || 0), 0) / items.length).toFixed(1)
    : "—";

  container.innerHTML = `
    ${
      items.length
        ? renderKpis([
            { label: "Subjects Graded", value: items.length, icon: "clipboard" },
            { label: "Pass Rate", value: passRate, note: `${passedCount} passed, ${failedCount} failed`, icon: "checkSquare" },
            { label: "Average Total", value: avgTotal, icon: "award" },
          ])
        : ""
    }
    <div class="panel">
      <div class="panel-head">
        <h2 class="panel-title">Academic Results</h2>
        ${
          items.length
            ? `<div class="toolbar-group">
                <span class="badge badge-ok">${passedCount} Passed</span>
                ${failedCount ? `<span class="badge badge-danger">${failedCount} Failed</span>` : ""}
              </div>`
            : ""
        }
      </div>
      <div class="table-wrap">
        <table>
          <thead>
            <tr>
              <th>#</th>
              <th>Subject</th>
              <th>Assignment Marks</th>
              <th>Exam Marks</th>
              <th>Total</th>
              <th>Status</th>
            </tr>
          </thead>
          <tbody>
            ${
              items.length
                ? items
                    .map((r) => {
                      const total = Number(
                        r.total_marks ?? Number(r.assignment_marks || 0) + Number(r.exam_marks || 0)
                      );
                      const pctBadge =
                        total >= 0 && total <= 100
                          ? `<span class="badge ${r.passed ? "badge-ok" : "badge-danger"}" style="margin-left:6px;">${Math.round(total)}%</span>`
                          : "";
                      return `
                <tr>
                  <td class="mono">${r.id}</td>
                  <td>${esc(r.subject_name)}</td>
                  <td class="mono">${r.assignment_marks}</td>
                  <td class="mono">${r.exam_marks}</td>
                  <td class="mono">
                    <strong style="color:var(--accent);font-weight:700;">${total}</strong>${pctBadge}
                  </td>
                  <td>${
                    r.passed
                      ? `<span class="badge badge-ok">Pass</span>`
                      : `<span class="badge badge-danger">Fail</span>`
                  }</td>
                </tr>`;
                    })
                    .join("")
                : `<tr><td colspan="6" class="empty-state">No results published yet.</td></tr>`
            }
          </tbody>
        </table>
      </div>
    </div>
  `;
}

async function renderLeaves(container) {
  let items = [];

  async function load() {
    items = (await apiFetch("/student/leaves/")).items;
    draw();
  }

  function draw() {
    container.innerHTML = `
      <div class="panel">
        <div class="panel-head"><h2 class="panel-title">Apply for Leave</h2></div>
        <div class="panel-body">
          <form id="stu-leave-form">
            <div class="field" style="max-width:240px;">
              <label>Leave Date</label>
              <input class="input" type="date" name="leave_date" required />
            </div>
            <div class="field">
              <label>Reason</label>
              <textarea class="textarea" name="leave_message" rows="3" required></textarea>
            </div>
            <button class="btn btn-primary btn-icon" type="submit">${icon("check")}<span>Submit Request</span></button>
          </form>
        </div>
      </div>

      <div class="panel">
        <div class="panel-head"><h2 class="panel-title">Leave History</h2></div>
        <div class="table-wrap">
          <table>
            <thead><tr><th>ID</th><th>Date</th><th>Reason</th><th>Status</th></tr></thead>
            <tbody>
              ${
                items.length
                  ? items
                      .map(
                        (lv) => `
                  <tr>
                    <td class="mono">${lv.id}</td>
                    <td class="mono">${esc(lv.leave_date)}</td>
                    <td>${esc(lv.leave_message)}</td>
                    <td>${leaveBadge(lv.leave_status)}</td>
                  </tr>`
                      )
                      .join("")
                  : `<tr><td colspan="4" class="empty-state">No leave applications yet.</td></tr>`
              }
            </tbody>
          </table>
        </div>
      </div>
    `;

    container.querySelector("#stu-leave-form").addEventListener("submit", async (e) => {
      e.preventDefault();
      const fd = new FormData(e.target);
      try {
        await apiFetch("/student/leaves/", {
          method: "POST",
          body: { leave_date: fd.get("leave_date"), leave_message: fd.get("leave_message") },
        });
        toast("Leave application submitted.");
        load();
      } catch (err) {
        toast(err.message, true);
      }
    });
  }

  await load();
}

async function renderFeedback(container) {
  let items = [];

  async function load() {
    items = (await apiFetch("/student/feedback/")).items;
    draw();
  }

  function draw() {
    container.innerHTML = `
      <div class="panel">
        <div class="panel-head"><h2 class="panel-title">Send Feedback to HOD</h2></div>
        <div class="panel-body">
          <form id="stu-fb-form">
            <div class="field">
              <label>Message</label>
              <textarea class="textarea" name="feedback" rows="3" required></textarea>
            </div>
            <button class="btn btn-primary btn-icon" type="submit">${icon("mail")}<span>Send Feedback</span></button>
          </form>
        </div>
      </div>

      <div class="panel">
        <div class="panel-head"><h2 class="panel-title">Sent Feedback</h2></div>
        <div class="table-wrap">
          <table>
            <thead><tr><th>ID</th><th>Message</th><th>Date</th><th>HOD Reply</th></tr></thead>
            <tbody>
              ${
                items.length
                  ? items
                      .map(
                        (fb) => `
                  <tr>
                    <td class="mono">${fb.id}</td>
                    <td>${esc(fb.feedback)}</td>
                    <td class="mono muted">${fmtDate(fb.created_at)}</td>
                    <td>${fb.feedback_reply ? esc(fb.feedback_reply) : `<span class="muted">Awaiting reply</span>`}</td>
                  </tr>`
                      )
                      .join("")
                  : `<tr><td colspan="4" class="empty-state">No feedback sent yet.</td></tr>`
              }
            </tbody>
          </table>
        </div>
      </div>
    `;

    container.querySelector("#stu-fb-form").addEventListener("submit", async (e) => {
      e.preventDefault();
      const fd = new FormData(e.target);
      try {
        await apiFetch("/student/feedback/", { method: "POST", body: { feedback: fd.get("feedback") } });
        toast("Feedback sent.");
        load();
      } catch (err) {
        toast(err.message, true);
      }
    });
  }

  await load();
}
