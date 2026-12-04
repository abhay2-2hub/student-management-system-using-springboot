import { apiFetch } from "../api.js";
import { esc, fmtDate, leaveBadge, renderBarList, renderKpis, renderStackedBarList, toast } from "../ui.js";

export const STAFF_NAV = [
  {
    group: "Workspace",
    items: [
      { id: "overview", label: "Dashboard" },
      { id: "take-attendance", label: "Take Attendance" },
      { id: "update-attendance", label: "Update Attendance" },
      { id: "results", label: "Student Results" },
    ],
  },
  {
    group: "Personal",
    items: [
      { id: "leaves", label: "Leave Requests" },
      { id: "feedback", label: "Feedback to HOD" },
    ],
  },
];

export async function renderStaffPage(page, container) {
  switch (page) {
    case "take-attendance":
      return renderTakeAttendance(container);
    case "update-attendance":
      return renderUpdateAttendance(container);
    case "results":
      return renderResults(container);
    case "leaves":
      return renderStaffLeaves(container);
    case "feedback":
      return renderStaffFeedback(container);
    case "overview":
    default:
      return renderOverview(container);
  }
}

async function renderOverview(container) {
  container.innerHTML = `<div class="panel"><div class="panel-body muted">Loading dashboard...</div></div>`;
  const data = await apiFetch("/staff/dashboard/");
  const c = data.counts;

  container.innerHTML = `
    ${renderKpis([
      { label: "Students Assigned", value: c.students },
      { label: "Sessions Taken", value: c.attendance_taken },
      { label: "Approved Leaves", value: c.approved_leaves },
      { label: "Subjects", value: c.subjects },
    ])}

    <div class="grid-2">
      <div class="panel">
        <div class="panel-head"><h2 class="panel-title">Sessions by Subject</h2></div>
        <div class="panel-body">
          ${renderBarList(data.subject_stats.map((s) => ({ label: s.name, value: s.sessions })))}
        </div>
      </div>

      <div class="panel">
        <div class="panel-head">
          <h2 class="panel-title">Student Attendance</h2>
          <span class="muted mono">present / total</span>
        </div>
        <div class="panel-body">
          ${renderStackedBarList(
            data.student_stats.map((st) => ({ label: st.name, a: st.present, b: st.absent }))
          )}
        </div>
      </div>
    </div>
  `;
}

async function renderTakeAttendance(container) {
  const meta = await apiFetch("/staff/meta/");
  if (!meta.subjects.length) {
    container.innerHTML = `<div class="panel"><div class="panel-body empty-state">No subjects assigned to your account.</div></div>`;
    return;
  }

  const today = new Date().toISOString().slice(0, 10);

  container.innerHTML = `
    <div class="panel">
      <div class="panel-head"><h2 class="panel-title">Take Attendance</h2></div>
      <div class="panel-body">
        <div class="form-grid">
          <div class="field">
            <label>Subject</label>
            <select class="select" id="ta-subject">
              ${meta.subjects.map((s) => `<option value="${s.id}">${esc(s.subject_name)} (${esc(s.course_name)})</option>`).join("")}
            </select>
          </div>
          <div class="field">
            <label>Session Year</label>
            <select class="select" id="ta-session">
              ${meta.sessions.map((sy) => `<option value="${sy.id}">${esc(sy.label)}</option>`).join("")}
            </select>
          </div>
        </div>
        <button class="btn btn-primary" id="ta-load">Load Students</button>
        <div id="ta-roll" style="margin-top:16px;"></div>
      </div>
    </div>
  `;

  container.querySelector("#ta-load").addEventListener("click", async () => {
    const subjectId = container.querySelector("#ta-subject").value;
    const sessionId = container.querySelector("#ta-session").value;
    const roll = container.querySelector("#ta-roll");
    try {
      const res = await apiFetch(`/staff/students/?subject_id=${subjectId}&session_year_id=${sessionId}`);
      if (!res.items.length) {
        roll.innerHTML = `<div class="empty-state">No students enrolled in this course and session.</div>`;
        return;
      }

      roll.innerHTML = `
        <div class="field" style="max-width:240px;">
          <label>Attendance Date</label>
          <input class="input" type="date" id="ta-date" value="${today}" />
        </div>
        <div class="toolbar-group">
          <button type="button" class="btn btn-sm" id="ta-all">Mark All Present</button>
          <button type="button" class="btn btn-sm" id="ta-none">Mark All Absent</button>
        </div>
        <div class="check-grid">
          ${res.items
            .map(
              (st) => `
            <label class="check-card">
              <span><input type="checkbox" name="stu" value="${st.admin_id}" checked />${esc(st.name)}</span>
              <span class="mono muted">#${st.admin_id}</span>
            </label>`
            )
            .join("")}
        </div>
        <button class="btn btn-primary" id="ta-save">Save Attendance</button>
      `;

      roll.querySelector("#ta-all").addEventListener("click", () => {
        roll.querySelectorAll('input[name="stu"]').forEach((c) => (c.checked = true));
      });
      roll.querySelector("#ta-none").addEventListener("click", () => {
        roll.querySelectorAll('input[name="stu"]').forEach((c) => (c.checked = false));
      });

      roll.querySelector("#ta-save").addEventListener("click", async (e) => {
        const dateVal = roll.querySelector("#ta-date").value;
        if (!dateVal) {
          toast("Select an attendance date.", true);
          return;
        }
        const records = Array.from(roll.querySelectorAll('input[name="stu"]')).map((cb) => ({
          admin_id: Number(cb.value),
          status: cb.checked,
        }));
        e.target.disabled = true;
        try {
          await apiFetch("/staff/attendance/", {
            method: "POST",
            body: {
              subject_id: Number(subjectId),
              session_year_id: Number(sessionId),
              attendance_date: dateVal,
              records,
            },
          });
          toast("Attendance saved.");
          roll.innerHTML = "";
        } catch (err) {
          toast(err.message, true);
        } finally {
          if (document.body.contains(e.target)) e.target.disabled = false;
        }
      });
    } catch (err) {
      toast(err.message, true);
    }
  });
}

async function renderUpdateAttendance(container) {
  const meta = await apiFetch("/staff/meta/");
  if (!meta.subjects.length) {
    container.innerHTML = `<div class="panel"><div class="panel-body empty-state">No subjects assigned to your account.</div></div>`;
    return;
  }

  container.innerHTML = `
    <div class="panel">
      <div class="panel-head"><h2 class="panel-title">Update Attendance</h2></div>
      <div class="panel-body">
        <div class="form-grid">
          <div class="field">
            <label>Subject</label>
            <select class="select" id="ua-subject">
              ${meta.subjects.map((s) => `<option value="${s.id}">${esc(s.subject_name)}</option>`).join("")}
            </select>
          </div>
          <div class="field">
            <label>Session Year</label>
            <select class="select" id="ua-session">
              ${meta.sessions.map((sy) => `<option value="${sy.id}">${esc(sy.label)}</option>`).join("")}
            </select>
          </div>
        </div>
        <button class="btn btn-primary" id="ua-dates-btn">Fetch Recorded Dates</button>
        <div id="ua-dates-wrap" style="margin-top:16px;"></div>
        <div id="ua-roll-wrap" style="margin-top:16px;"></div>
      </div>
    </div>
  `;

  container.querySelector("#ua-dates-btn").addEventListener("click", async () => {
    const subjectId = container.querySelector("#ua-subject").value;
    const sessionId = container.querySelector("#ua-session").value;
    const datesWrap = container.querySelector("#ua-dates-wrap");
    const rollWrap = container.querySelector("#ua-roll-wrap");
    rollWrap.innerHTML = "";

    try {
      const res = await apiFetch(`/staff/attendance/?subject_id=${subjectId}&session_year_id=${sessionId}`);
      if (!res.items.length) {
        datesWrap.innerHTML = `<div class="empty-state">No recorded attendance dates found.</div>`;
        return;
      }
      datesWrap.innerHTML = `
        <div class="toolbar-group">
          <select class="select" id="ua-date-select" style="width:auto;min-width:200px;">
            ${res.items.map((d) => `<option value="${d.id}">${esc(d.attendance_date)}</option>`).join("")}
          </select>
          <button class="btn" id="ua-load-roll">Load Roll</button>
        </div>
      `;

      datesWrap.querySelector("#ua-load-roll").addEventListener("click", async () => {
        const attId = datesWrap.querySelector("#ua-date-select").value;
        const detail = await apiFetch(`/staff/attendance/${attId}/`);
        rollWrap.innerHTML = `
          <div class="check-grid">
            ${detail.items
              .map(
                (st) => `
              <label class="check-card">
                <span><input type="checkbox" name="ust" value="${st.admin_id}" ${st.status ? "checked" : ""} />${esc(st.name)}</span>
                <span class="mono muted">#${st.admin_id}</span>
              </label>`
              )
              .join("")}
          </div>
          <button class="btn btn-primary" id="ua-save">Update Attendance</button>
        `;

        rollWrap.querySelector("#ua-save").addEventListener("click", async () => {
          const records = Array.from(rollWrap.querySelectorAll('input[name="ust"]')).map((cb) => ({
            admin_id: Number(cb.value),
            status: cb.checked,
          }));
          await apiFetch(`/staff/attendance/${attId}/`, { method: "PUT", body: { records } });
          toast("Attendance updated.");
        });
      });
    } catch (err) {
      toast(err.message, true);
    }
  });
}

async function renderResults(container) {
  const [meta, resList] = await Promise.all([apiFetch("/staff/meta/"), apiFetch("/staff/results/")]);
  let results = resList.items;

  function draw() {
    container.innerHTML = `
      <div class="panel">
        <div class="panel-head"><h2 class="panel-title">Add / Update Student Result</h2></div>
        <div class="panel-body">
          ${
            meta.subjects.length
              ? `
            <div class="form-grid">
              <div class="field">
                <label>Subject</label>
                <select class="select" id="res-subject">
                  ${meta.subjects.map((s) => `<option value="${s.id}">${esc(s.subject_name)} (${esc(s.course_name)})</option>`).join("")}
                </select>
              </div>
              <div class="field">
                <label>Session Year</label>
                <select class="select" id="res-session">
                  ${meta.sessions.map((sy) => `<option value="${sy.id}">${esc(sy.label)}</option>`).join("")}
                </select>
              </div>
            </div>
            <button class="btn" id="res-load">Load Students</button>
            <div id="res-form-area" style="margin-top:16px;"></div>`
              : `<div class="empty-state">No subjects assigned to your account.</div>`
          }
        </div>
      </div>

      <div class="panel">
        <div class="panel-head"><h2 class="panel-title">Recorded Results (${results.length})</h2></div>
        <div class="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Student</th>
                <th>Subject</th>
                <th>Assignment</th>
                <th>Exam</th>
                <th>Status</th>
              </tr>
            </thead>
            <tbody>
              ${
                results.length
                  ? results
                      .map(
                        (r) => `
                  <tr>
                    <td>${esc(r.student_name)}</td>
                    <td>${esc(r.subject_name)}</td>
                    <td class="mono">${r.assignment_marks}</td>
                    <td class="mono">${r.exam_marks}</td>
                    <td>${r.exam_marks >= 40 ? `<span class="badge badge-ok">Pass</span>` : `<span class="badge badge-danger">Fail</span>`}</td>
                  </tr>`
                      )
                      .join("")
                  : `<tr><td colspan="5" class="empty-state">No results recorded yet.</td></tr>`
              }
            </tbody>
          </table>
        </div>
      </div>
    `;

    const loadBtn = container.querySelector("#res-load");
    if (!loadBtn) return;

    loadBtn.addEventListener("click", async () => {
      const subjectId = container.querySelector("#res-subject").value;
      const sessionId = container.querySelector("#res-session").value;
      const area = container.querySelector("#res-form-area");

      try {
        const res = await apiFetch(`/staff/students/?subject_id=${subjectId}&session_year_id=${sessionId}`);
        if (!res.items.length) {
          area.innerHTML = `<div class="empty-state">No enrolled students found.</div>`;
          return;
        }

        const first = res.items[0];
        area.innerHTML = `
          <form id="res-save-form">
            <div class="field">
              <label>Student</label>
              <select class="select" id="res-student" name="student_admin_id">
                ${res.items.map((st) => `<option value="${st.admin_id}">#${st.admin_id} — ${esc(st.name)}</option>`).join("")}
              </select>
            </div>
            <div class="form-grid">
              <div class="field">
                <label>Assignment Marks</label>
                <input class="input" type="number" step="0.5" name="assignment_marks" id="res-assign" required value="${first.existing_result?.assignment_marks ?? ""}" />
              </div>
              <div class="field">
                <label>Exam Marks</label>
                <input class="input" type="number" step="0.5" name="exam_marks" id="res-exam" required value="${first.existing_result?.exam_marks ?? ""}" />
              </div>
            </div>
            <button class="btn btn-primary" type="submit">Save Result</button>
          </form>
        `;

        area.querySelector("#res-student").addEventListener("change", (e) => {
          const st = res.items.find((x) => String(x.admin_id) === e.target.value);
          area.querySelector("#res-assign").value = st?.existing_result?.assignment_marks ?? "";
          area.querySelector("#res-exam").value = st?.existing_result?.exam_marks ?? "";
        });

        area.querySelector("#res-save-form").addEventListener("submit", async (e) => {
          e.preventDefault();
          const fd = new FormData(e.target);
          await apiFetch("/staff/results/", {
            method: "POST",
            body: {
              subject_id: Number(subjectId),
              student_admin_id: Number(fd.get("student_admin_id")),
              assignment_marks: Number(fd.get("assignment_marks")),
              exam_marks: Number(fd.get("exam_marks")),
            },
          });
          toast("Result saved.");
          const updated = await apiFetch("/staff/results/");
          results = updated.items;
          draw();
        });
      } catch (err) {
        toast(err.message, true);
      }
    });
  }

  draw();
}

async function renderStaffLeaves(container) {
  let items = [];

  async function load() {
    items = (await apiFetch("/staff/leaves/")).items;
    draw();
  }

  function draw() {
    container.innerHTML = `
      <div class="panel">
        <div class="panel-head"><h2 class="panel-title">Apply for Leave</h2></div>
        <div class="panel-body">
          <form id="staff-leave-form">
            <div class="field" style="max-width:240px;">
              <label>Leave Date</label>
              <input class="input" type="date" name="leave_date" required />
            </div>
            <div class="field">
              <label>Reason</label>
              <textarea class="textarea" name="leave_message" rows="3" required></textarea>
            </div>
            <button class="btn btn-primary" type="submit">Submit Request</button>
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
                  : `<tr><td colspan="4" class="empty-state">No leave applications submitted.</td></tr>`
              }
            </tbody>
          </table>
        </div>
      </div>
    `;

    container.querySelector("#staff-leave-form").addEventListener("submit", async (e) => {
      e.preventDefault();
      const fd = new FormData(e.target);
      try {
        await apiFetch("/staff/leaves/", {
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

async function renderStaffFeedback(container) {
  let items = [];

  async function load() {
    items = (await apiFetch("/staff/feedback/")).items;
    draw();
  }

  function draw() {
    container.innerHTML = `
      <div class="panel">
        <div class="panel-head"><h2 class="panel-title">Send Feedback to HOD</h2></div>
        <div class="panel-body">
          <form id="staff-fb-form">
            <div class="field">
              <label>Message</label>
              <textarea class="textarea" name="feedback" rows="3" required></textarea>
            </div>
            <button class="btn btn-primary" type="submit">Send Feedback</button>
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

    container.querySelector("#staff-fb-form").addEventListener("submit", async (e) => {
      e.preventDefault();
      const fd = new FormData(e.target);
      try {
        await apiFetch("/staff/feedback/", { method: "POST", body: { feedback: fd.get("feedback") } });
        toast("Feedback sent.");
        load();
      } catch (err) {
        toast(err.message, true);
      }
    });
  }

  await load();
}
