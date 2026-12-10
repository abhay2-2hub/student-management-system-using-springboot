import { apiFetch, BACKEND_ORIGIN } from "../api.js";
import {
  confirmModal,
  esc,
  fmtDate,
  fmtDateTime,
  icon,
  leaveBadge,
  openModal,
  renderBarList,
  renderKpis,
  renderSkeleton,
  renderStackedBarList,
  toast,
} from "../ui.js";

function auditStatusBadge(status) {
  if (status === "SUCCESS") return `<span class="badge badge-ok">SUCCESS</span>`;
  if (status === "DENIED") return `<span class="badge badge-danger">DENIED</span>`;
  if (status === "FAILURE") return `<span class="badge badge-warn">FAILURE</span>`;
  return `<span class="badge badge-neutral">${esc(status || "UNKNOWN")}</span>`;
}

const AUDIT_ACTIONS = [
  "ALL",
  "LOGIN_SUCCESS",
  "LOGIN_FAILURE",
  "LOGOUT",
  "PROFILE_UPDATE",
  "STAFF_CREATE",
  "STAFF_UPDATE",
  "STAFF_DELETE",
  "STUDENT_CREATE",
  "STUDENT_UPDATE",
  "STUDENT_DELETE",
  "COURSE_CREATE",
  "COURSE_UPDATE",
  "COURSE_DELETE",
  "SUBJECT_CREATE",
  "SUBJECT_UPDATE",
  "SUBJECT_DELETE",
  "SESSION_CREATE",
  "SESSION_UPDATE",
  "SESSION_DELETE",
  "ATTENDANCE_CREATE",
  "ATTENDANCE_UPDATE",
  "RESULT_UPSERT",
  "LEAVE_APPLY",
  "LEAVE_APPROVE",
  "LEAVE_REJECT",
  "FEEDBACK_SUBMIT",
  "FEEDBACK_REPLY",
  "ACCESS_DENIED",
  "AUTH_REQUIRED",
];

const AUDIT_STATUSES = ["ALL", "SUCCESS", "FAILURE", "DENIED"];

export const ADMIN_NAV = [
  {
    group: "Overview",
    items: [
      { id: "overview", label: "Dashboard", icon: "dashboard" },
      { id: "attendance", label: "Attendance Records", icon: "clipboard" },
      { id: "audit-logs", label: "Audit Logs", icon: "shield" },
    ],
  },
  {
    group: "Directory",
    items: [
      { id: "students", label: "Students", icon: "users" },
      { id: "staff", label: "Staff", icon: "user" },
    ],
  },
  {
    group: "Academics",
    items: [
      { id: "courses", label: "Courses", icon: "book" },
      { id: "subjects", label: "Subjects", icon: "layers" },
      { id: "sessions", label: "Session Years", icon: "calendar" },
    ],
  },
  {
    group: "Requests",
    items: [
      { id: "leaves", label: "Leave Requests", icon: "calendar" },
      { id: "feedback", label: "Feedback Inbox", icon: "mail" },
    ],
  },
];

export async function renderAdminPage(page, container, navigate) {
  switch (page) {
    case "staff":
      return renderStaff(container);
    case "students":
      return renderStudents(container);
    case "courses":
      return renderCourses(container);
    case "subjects":
      return renderSubjects(container);
    case "sessions":
      return renderSessions(container);
    case "attendance":
      return renderAttendance(container);
    case "audit-logs":
      return renderAuditLogs(container);
    case "leaves":
      return renderLeaves(container);
    case "feedback":
      return renderFeedback(container);
    case "overview":
    default:
      return renderOverview(container, navigate);
  }
}

async function renderOverview(container, navigate) {
  container.innerHTML = `<div class="panel"><div class="panel-body">${renderSkeleton(4)}</div></div>`;
  const data = await apiFetch("/hod/dashboard/");
  const c = data.counts;

  const pendingLeaves = c.pending_student_leaves + c.pending_staff_leaves;
  const unrepliedFb = c.unreplied_student_feedback + c.unreplied_staff_feedback;

  container.innerHTML = `
    ${renderKpis([
      { label: "Students", value: c.students, icon: "users" },
      { label: "Staff Members", value: c.staff, icon: "user" },
      { label: "Courses", value: c.courses, icon: "book" },
      { label: "Subjects", value: c.subjects, icon: "layers" },
      {
        label: "Pending Leaves",
        value: pendingLeaves,
        note: `${c.pending_student_leaves} student, ${c.pending_staff_leaves} staff`,
        icon: "calendar",
      },
      {
        label: "Open Feedback",
        value: unrepliedFb,
        note: `${c.unreplied_student_feedback} student, ${c.unreplied_staff_feedback} staff`,
        icon: "mail",
      },
    ])}

    <div class="grid-2">
      <div class="panel">
        <div class="panel-head">
          <h2 class="panel-title">Students by Course</h2>
          <button class="btn btn-sm" data-go="courses">Manage</button>
        </div>
        <div class="panel-body">
          ${renderBarList(data.course_breakdown.map((x) => ({ label: x.name, value: x.students })))}
        </div>
      </div>

      <div class="panel">
        <div class="panel-head">
          <h2 class="panel-title">Subjects by Course</h2>
          <button class="btn btn-sm" data-go="subjects">Manage</button>
        </div>
        <div class="panel-body">
          ${renderBarList(data.course_breakdown.map((x) => ({ label: x.name, value: x.subjects, tone: "ok" })))}
        </div>
      </div>
    </div>

    <div class="grid-2">
      <div class="panel">
        <div class="panel-head">
          <h2 class="panel-title">Staff Sessions vs Approved Leave</h2>
          <span class="muted mono">sessions / leaves</span>
        </div>
        <div class="panel-body">
          ${renderBarList(
            data.staff_activity.map((x) => ({
              label: x.name,
              value: x.attendance_sessions,
              display: `${x.attendance_sessions} / ${x.approved_leaves}`,
            }))
          )}
        </div>
      </div>

      <div class="panel">
        <div class="panel-head">
          <h2 class="panel-title">Student Attendance Ratio</h2>
          <span class="muted mono">present / total</span>
        </div>
        <div class="panel-body">
          ${renderStackedBarList(
            data.student_activity.map((x) => ({
              label: x.name,
              a: x.present,
              b: x.absent_or_leave,
            })),
            "Present",
            "Absent / Leave"
          )}
        </div>
      </div>
    </div>
  `;

  container.querySelectorAll("[data-go]").forEach((btn) => {
    btn.addEventListener("click", () => navigate(btn.dataset.go));
  });
}

async function renderStaff(container) {
  let query = "";
  let items = [];

  async function load() {
    const res = await apiFetch("/hod/staff/");
    items = res.items;
    draw();
  }

  function draw() {
    const filtered = items.filter((s) =>
      `${s.full_name} ${s.username} ${s.email} ${s.address}`.toLowerCase().includes(query.toLowerCase())
    );

    container.innerHTML = `
      <div class="panel">
        <div class="panel-head">
          <h2 class="panel-title">Staff Directory (${filtered.length})</h2>
          <div class="toolbar-group">
            <input type="search" class="input input-sm" id="staff-search" placeholder="Filter staff..." value="${esc(query)}" />
            <button class="btn btn-primary btn-sm btn-icon" id="add-staff-btn">${icon("plus")} Add Staff</button>
          </div>
        </div>
        <div class="table-wrap">
          <table>
            <thead>
              <tr>
                <th>ID</th>
                <th>Name</th>
                <th>Username</th>
                <th>Email</th>
                <th>Address</th>
                <th>Joined</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              ${
                filtered.length
                  ? filtered
                      .map(
                        (s) => `
                  <tr>
                    <td class="mono">${s.admin_id}</td>
                    <td>${esc(s.full_name)}</td>
                    <td class="mono">${esc(s.username)}</td>
                    <td>${esc(s.email)}</td>
                    <td class="muted">${esc(s.address || "—")}</td>
                    <td class="mono muted">${fmtDate(s.date_joined)}</td>
                    <td>
                      <div class="toolbar-group" style="flex-wrap:nowrap;">
                        <button class="btn btn-sm btn-icon" data-edit="${s.admin_id}">${icon("edit")} Edit</button>
                        <button class="btn btn-sm btn-danger btn-icon" data-del="${s.admin_id}">${icon("trash")} Delete</button>
                      </div>
                    </td>
                  </tr>`
                      )
                      .join("")
                  : `<tr><td colspan="7" class="empty-state">No matching staff records.</td></tr>`
              }
            </tbody>
          </table>
        </div>
      </div>
    `;

    const searchEl = container.querySelector("#staff-search");
    searchEl.addEventListener("input", (e) => {
      const pos = e.target.selectionStart ?? e.target.value.length;
      query = e.target.value;
      draw();
      const refocused = container.querySelector("#staff-search");
      refocused.focus();
      refocused.setSelectionRange(pos, pos);
    });

    container.querySelector("#add-staff-btn").addEventListener("click", () => openStaffModal(null, load));

    container.querySelectorAll("[data-edit]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const staff = items.find((x) => String(x.admin_id) === btn.dataset.edit);
        if (staff) openStaffModal(staff, load);
      });
    });

    container.querySelectorAll("[data-del]").forEach((btn) => {
      btn.addEventListener("click", async () => {
        const ok = await confirmModal({
          title: "Delete Staff Member",
          message: "Delete this staff account?",
          confirmLabel: "Delete",
          danger: true,
        });
        if (!ok) return;
        try {
          await apiFetch(`/hod/staff/${btn.dataset.del}/`, { method: "DELETE" });
          toast("Staff removed.");
          load();
        } catch (err) {
          toast(err.message, true);
        }
      });
    });
  }

  await load();
}

function openStaffModal(staff, onDone) {
  const isEdit = Boolean(staff);
  openModal({
    title: isEdit ? `Edit Staff — ${staff.full_name}` : "Add Staff Member",
    submitLabel: isEdit ? "Update Staff" : "Create Staff",
    bodyHtml: `
      <div class="form-grid">
        <div class="field">
          <label>First Name</label>
          <input class="input" name="first_name" required value="${esc(staff?.first_name || "")}" />
        </div>
        <div class="field">
          <label>Last Name</label>
          <input class="input" name="last_name" required value="${esc(staff?.last_name || "")}" />
        </div>
      </div>
      <div class="form-grid">
        <div class="field">
          <label>Username</label>
          <input class="input" name="username" required value="${esc(staff?.username || "")}" />
        </div>
        <div class="field">
          <label>Email</label>
          <input class="input" type="email" name="email" required value="${esc(staff?.email || "")}" />
        </div>
      </div>
      ${
        isEdit
          ? ""
          : `<div class="field">
              <label>Password</label>
              <input class="input" type="password" name="password" required />
            </div>`
      }
      <div class="field">
        <label>Address</label>
        <input class="input" name="address" value="${esc(staff?.address || "")}" />
      </div>
    `,
    onSubmit: async (fd, close) => {
      const body = Object.fromEntries(fd.entries());
      if (isEdit) {
        await apiFetch(`/hod/staff/${staff.admin_id}/`, { method: "PUT", body });
        toast("Staff updated.");
      } else {
        await apiFetch("/hod/staff/", { method: "POST", body });
        toast("Staff added.");
      }
      close();
      onDone();
    },
  });
}

async function renderStudents(container) {
  let query = "";
  let courseFilter = "";
  let students = [];
  let courses = [];
  let sessions = [];

  async function load() {
    const [stRes, cRes, sRes] = await Promise.all([
      apiFetch("/hod/students/"),
      apiFetch("/hod/courses/"),
      apiFetch("/hod/sessions/"),
    ]);
    students = stRes.items;
    courses = cRes.items;
    sessions = sRes.items;
    draw();
  }

  function draw() {
    const filtered = students.filter((s) => {
      const matchesCourse = !courseFilter || String(s.course_id) === courseFilter;
      const hay = `${s.full_name} ${s.username} ${s.email} ${s.course_name}`.toLowerCase();
      return matchesCourse && hay.includes(query.toLowerCase());
    });

    container.innerHTML = `
      <div class="panel">
        <div class="panel-head">
          <h2 class="panel-title">Students (${filtered.length})</h2>
          <div class="toolbar-group">
            <select class="select" id="course-filter" style="width:auto;">
              <option value="">All Courses</option>
              ${courses.map((c) => `<option value="${c.id}" ${courseFilter === String(c.id) ? "selected" : ""}>${esc(c.course_name)}</option>`).join("")}
            </select>
            <input type="search" class="input input-sm" id="student-search" placeholder="Filter students..." value="${esc(query)}" />
            <button class="btn btn-primary btn-sm btn-icon" id="add-student-btn">${icon("plus")} Add Student</button>
          </div>
        </div>
        <div class="table-wrap">
          <table>
            <thead>
              <tr>
                <th>ID</th>
                <th>Student</th>
                <th>Username</th>
                <th>Email</th>
                <th>Course</th>
                <th>Session</th>
                <th>Gender</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              ${
                filtered.length
                  ? filtered
                      .map((s) => {
                        const initials = (s.full_name || s.username || "S")
                          .trim()
                          .split(/\s+/)
                          .slice(0, 2)
                          .map((p) => p[0]?.toUpperCase() || "")
                          .join("") || "S";
                        const avatarHtml = s.profile_pic
                          ? `<img class="avatar-sm" src="${BACKEND_ORIGIN}${esc(s.profile_pic)}" alt="${esc(s.full_name)}" onerror="this.style.display='none';this.nextElementSibling.style.display='inline-flex';" /><span class="avatar-initials" style="display:none;">${esc(initials)}</span>`
                          : `<span class="avatar-initials">${esc(initials)}</span>`;
                        return `
                    <tr>
                      <td class="mono">${s.admin_id}</td>
                      <td><div class="student-cell">${avatarHtml}<span>${esc(s.full_name)}</span></div></td>
                      <td class="mono">${esc(s.username)}</td>
                      <td>${esc(s.email)}</td>
                      <td>${esc(s.course_name)}</td>
                      <td class="mono" style="white-space:nowrap;font-size:11.5px;">${esc(s.session_label)}</td>
                      <td>${esc(s.gender)}</td>
                      <td>
                        <div class="toolbar-group" style="flex-wrap:nowrap;">
                          <button class="btn btn-sm btn-icon" data-edit="${s.admin_id}">${icon("edit")} Edit</button>
                          <button class="btn btn-sm btn-danger btn-icon" data-del="${s.admin_id}">${icon("trash")} Delete</button>
                        </div>
                      </td>
                    </tr>`;
                      })
                      .join("")
                  : `<tr><td colspan="8" class="empty-state">No matching students.</td></tr>`
              }
            </tbody>
          </table>
        </div>
      </div>
    `;

    container.querySelector("#course-filter").addEventListener("change", (e) => {
      courseFilter = e.target.value;
      draw();
    });

    const searchEl = container.querySelector("#student-search");
    searchEl.addEventListener("input", (e) => {
      const pos = e.target.selectionStart ?? e.target.value.length;
      query = e.target.value;
      draw();
      const refocused = container.querySelector("#student-search");
      refocused.focus();
      refocused.setSelectionRange(pos, pos);
    });

    container.querySelector("#add-student-btn").addEventListener("click", () => {
      if (!courses.length || !sessions.length) {
        toast("Create at least one course and session year first.", true);
        return;
      }
      openStudentModal(null, courses, sessions, load);
    });

    container.querySelectorAll("[data-edit]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const stu = students.find((x) => String(x.admin_id) === btn.dataset.edit);
        if (stu) openStudentModal(stu, courses, sessions, load);
      });
    });

    container.querySelectorAll("[data-del]").forEach((btn) => {
      btn.addEventListener("click", async () => {
        const ok = await confirmModal({
          title: "Delete Student",
          message: "Delete this student account?",
          confirmLabel: "Delete",
          danger: true,
        });
        if (!ok) return;
        try {
          await apiFetch(`/hod/students/${btn.dataset.del}/`, { method: "DELETE" });
          toast("Student removed.");
          load();
        } catch (err) {
          toast(err.message, true);
        }
      });
    });
  }

  await load();
}

function openStudentModal(student, courses, sessions, onDone) {
  const isEdit = Boolean(student);
  openModal({
    title: isEdit ? `Edit Student — ${student.full_name}` : "Add Student",
    submitLabel: isEdit ? "Update Student" : "Create Student",
    bodyHtml: `
      <div class="form-grid">
        <div class="field">
          <label>First Name</label>
          <input class="input" name="first_name" required value="${esc(student?.first_name || "")}" />
        </div>
        <div class="field">
          <label>Last Name</label>
          <input class="input" name="last_name" required value="${esc(student?.last_name || "")}" />
        </div>
      </div>
      <div class="form-grid">
        <div class="field">
          <label>Username</label>
          <input class="input" name="username" required value="${esc(student?.username || "")}" />
        </div>
        <div class="field">
          <label>Email</label>
          <input class="input" type="email" name="email" required value="${esc(student?.email || "")}" />
        </div>
      </div>
      ${
        isEdit
          ? ""
          : `<div class="field">
              <label>Password</label>
              <input class="input" type="password" name="password" required />
            </div>`
      }
      <div class="form-grid">
        <div class="field">
          <label>Course</label>
          <select class="select" name="course_id" required>
            ${courses.map((c) => `<option value="${c.id}" ${student?.course_id === c.id ? "selected" : ""}>${esc(c.course_name)}</option>`).join("")}
          </select>
        </div>
        <div class="field">
          <label>Session Year</label>
          <select class="select" name="session_year_id" required>
            ${sessions.map((sy) => `<option value="${sy.id}" ${student?.session_year_id === sy.id ? "selected" : ""}>${esc(sy.label)}</option>`).join("")}
          </select>
        </div>
      </div>
      <div class="form-grid">
        <div class="field">
          <label>Gender</label>
          <select class="select" name="gender">
            <option value="Male" ${student?.gender === "Male" ? "selected" : ""}>Male</option>
            <option value="Female" ${student?.gender === "Female" ? "selected" : ""}>Female</option>
          </select>
        </div>
        <div class="field">
          <label>Photo (optional)</label>
          <input class="input" type="file" name="profile_pic" accept="image/*" />
        </div>
      </div>
      <div class="field">
        <label>Address</label>
        <input class="input" name="address" value="${esc(student?.address || "")}" />
      </div>
    `,
    onSubmit: async (fd, close) => {
      const pic = fd.get("profile_pic");
      if (pic && pic.size === 0) fd.delete("profile_pic");
      if (isEdit) {
        await apiFetch(`/hod/students/${student.admin_id}/`, { method: "POST", body: fd });
        toast("Student updated.");
      } else {
        await apiFetch("/hod/students/", { method: "POST", body: fd });
        toast("Student added.");
      }
      close();
      onDone();
    },
  });
}

async function renderCourses(container) {
  let items = [];

  async function load() {
    const res = await apiFetch("/hod/courses/");
    items = res.items;
    draw();
  }

  function draw() {
    container.innerHTML = `
      <div class="panel">
        <div class="panel-head">
          <h2 class="panel-title">Courses (${items.length})</h2>
          <button class="btn btn-primary btn-sm btn-icon" id="add-course-btn">${icon("plus")} Add Course</button>
        </div>
        <div class="table-wrap">
          <table>
            <thead>
              <tr>
                <th>ID</th>
                <th>Course Name</th>
                <th>Created</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              ${
                items.length
                  ? items
                      .map(
                        (c) => `
                  <tr>
                    <td class="mono">${c.id}</td>
                    <td>${esc(c.course_name)}</td>
                    <td class="mono muted">${fmtDate(c.created_at)}</td>
                    <td>
                      <div class="toolbar-group" style="flex-wrap:nowrap;">
                        <button class="btn btn-sm btn-icon" data-edit="${c.id}">${icon("edit")} Edit</button>
                        <button class="btn btn-sm btn-danger btn-icon" data-del="${c.id}">${icon("trash")} Delete</button>
                      </div>
                    </td>
                  </tr>`
                      )
                      .join("")
                  : `<tr><td colspan="4" class="empty-state">No courses defined.</td></tr>`
              }
            </tbody>
          </table>
        </div>
      </div>
    `;

    container.querySelector("#add-course-btn").addEventListener("click", () => openCourseModal(null, load));
    container.querySelectorAll("[data-edit]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const course = items.find((x) => String(x.id) === btn.dataset.edit);
        if (course) openCourseModal(course, load);
      });
    });
    container.querySelectorAll("[data-del]").forEach((btn) => {
      btn.addEventListener("click", async () => {
        const ok = await confirmModal({
          title: "Delete Course",
          message: "Delete this course?",
          confirmLabel: "Delete",
          danger: true,
        });
        if (!ok) return;
        try {
          await apiFetch(`/hod/courses/${btn.dataset.del}/`, { method: "DELETE" });
          toast("Course deleted.");
          load();
        } catch (err) {
          toast(err.message, true);
        }
      });
    });
  }

  await load();
}

function openCourseModal(course, onDone) {
  const isEdit = Boolean(course);
  openModal({
    title: isEdit ? "Edit Course" : "Add Course",
    submitLabel: isEdit ? "Update" : "Create",
    bodyHtml: `
      <div class="field">
        <label>Course Name</label>
        <input class="input" name="course_name" required value="${esc(course?.course_name || "")}" placeholder="e.g. B.Sc. Computer Science" />
      </div>
    `,
    onSubmit: async (fd, close) => {
      const body = Object.fromEntries(fd.entries());
      if (isEdit) {
        await apiFetch(`/hod/courses/${course.id}/`, { method: "PUT", body });
        toast("Course updated.");
      } else {
        await apiFetch("/hod/courses/", { method: "POST", body });
        toast("Course added.");
      }
      close();
      onDone();
    },
  });
}

async function renderSubjects(container) {
  let subjects = [];
  let courses = [];
  let staffs = [];

  async function load() {
    const [subRes, cRes, stfRes] = await Promise.all([
      apiFetch("/hod/subjects/"),
      apiFetch("/hod/courses/"),
      apiFetch("/hod/staff/"),
    ]);
    subjects = subRes.items;
    courses = cRes.items;
    staffs = stfRes.items;
    draw();
  }

  function draw() {
    container.innerHTML = `
      <div class="panel">
        <div class="panel-head">
          <h2 class="panel-title">Subjects (${subjects.length})</h2>
          <button class="btn btn-primary btn-sm btn-icon" id="add-subject-btn">${icon("plus")} Add Subject</button>
        </div>
        <div class="table-wrap">
          <table>
            <thead>
              <tr>
                <th>ID</th>
                <th>Subject</th>
                <th>Course</th>
                <th>Assigned Staff</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              ${
                subjects.length
                  ? subjects
                      .map(
                        (s) => `
                  <tr>
                    <td class="mono">${s.id}</td>
                    <td>${esc(s.subject_name)}</td>
                    <td>${esc(s.course_name)}</td>
                    <td>${esc(s.staff_name)}</td>
                    <td>
                      <div class="toolbar-group" style="flex-wrap:nowrap;">
                        <button class="btn btn-sm btn-icon" data-edit="${s.id}">${icon("edit")} Edit</button>
                        <button class="btn btn-sm btn-danger btn-icon" data-del="${s.id}">${icon("trash")} Delete</button>
                      </div>
                    </td>
                  </tr>`
                      )
                      .join("")
                  : `<tr><td colspan="5" class="empty-state">No subjects created.</td></tr>`
              }
            </tbody>
          </table>
        </div>
      </div>
    `;

    container.querySelector("#add-subject-btn").addEventListener("click", () => {
      if (!courses.length || !staffs.length) {
        toast("Add at least one course and staff member first.", true);
        return;
      }
      openSubjectModal(null, courses, staffs, load);
    });
    container.querySelectorAll("[data-edit]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const sub = subjects.find((x) => String(x.id) === btn.dataset.edit);
        if (sub) openSubjectModal(sub, courses, staffs, load);
      });
    });
    container.querySelectorAll("[data-del]").forEach((btn) => {
      btn.addEventListener("click", async () => {
        const ok = await confirmModal({
          title: "Delete Subject",
          message: "Delete this subject?",
          confirmLabel: "Delete",
          danger: true,
        });
        if (!ok) return;
        try {
          await apiFetch(`/hod/subjects/${btn.dataset.del}/`, { method: "DELETE" });
          toast("Subject deleted.");
          load();
        } catch (err) {
          toast(err.message, true);
        }
      });
    });
  }

  await load();
}

function openSubjectModal(subject, courses, staffs, onDone) {
  const isEdit = Boolean(subject);
  openModal({
    title: isEdit ? "Edit Subject" : "Add Subject",
    submitLabel: isEdit ? "Update" : "Create",
    bodyHtml: `
      <div class="field">
        <label>Subject Name</label>
        <input class="input" name="subject_name" required value="${esc(subject?.subject_name || "")}" />
      </div>
      <div class="field">
        <label>Course</label>
        <select class="select" name="course_id" required>
          ${courses.map((c) => `<option value="${c.id}" ${subject?.course_id === c.id ? "selected" : ""}>${esc(c.course_name)}</option>`).join("")}
        </select>
      </div>
      <div class="field">
        <label>Assigned Staff</label>
        <select class="select" name="staff_id" required>
          ${staffs.map((st) => `<option value="${st.admin_id}" ${subject?.staff_id === st.admin_id ? "selected" : ""}>${esc(st.full_name)}</option>`).join("")}
        </select>
      </div>
    `,
    onSubmit: async (fd, close) => {
      const body = Object.fromEntries(fd.entries());
      if (isEdit) {
        await apiFetch(`/hod/subjects/${subject.id}/`, { method: "PUT", body });
        toast("Subject updated.");
      } else {
        await apiFetch("/hod/subjects/", { method: "POST", body });
        toast("Subject added.");
      }
      close();
      onDone();
    },
  });
}

async function renderSessions(container) {
  let items = [];

  async function load() {
    const res = await apiFetch("/hod/sessions/");
    items = res.items;
    draw();
  }

  function draw() {
    container.innerHTML = `
      <div class="panel">
        <div class="panel-head">
          <h2 class="panel-title">Session Years (${items.length})</h2>
          <button class="btn btn-primary btn-sm btn-icon" id="add-session-btn">${icon("plus")} Add Session</button>
        </div>
        <div class="table-wrap">
          <table>
            <thead>
              <tr>
                <th>ID</th>
                <th>Start Date</th>
                <th>End Date</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              ${
                items.length
                  ? items
                      .map(
                        (sy) => `
                  <tr>
                    <td class="mono">${sy.id}</td>
                    <td class="mono">${esc(sy.session_start_year)}</td>
                    <td class="mono">${esc(sy.session_end_year)}</td>
                    <td>
                      <div class="toolbar-group" style="flex-wrap:nowrap;">
                        <button class="btn btn-sm btn-icon" data-edit="${sy.id}">${icon("edit")} Edit</button>
                        <button class="btn btn-sm btn-danger btn-icon" data-del="${sy.id}">${icon("trash")} Delete</button>
                      </div>
                    </td>
                  </tr>`
                      )
                      .join("")
                  : `<tr><td colspan="4" class="empty-state">No session years configured.</td></tr>`
              }
            </tbody>
          </table>
        </div>
      </div>
    `;

    container.querySelector("#add-session-btn").addEventListener("click", () => openSessionModal(null, load));
    container.querySelectorAll("[data-edit]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const sy = items.find((x) => String(x.id) === btn.dataset.edit);
        if (sy) openSessionModal(sy, load);
      });
    });
    container.querySelectorAll("[data-del]").forEach((btn) => {
      btn.addEventListener("click", async () => {
        const ok = await confirmModal({
          title: "Delete Session Year",
          message: "Delete this session year?",
          confirmLabel: "Delete",
          danger: true,
        });
        if (!ok) return;
        try {
          await apiFetch(`/hod/sessions/${btn.dataset.del}/`, { method: "DELETE" });
          toast("Session deleted.");
          load();
        } catch (err) {
          toast(err.message, true);
        }
      });
    });
  }

  await load();
}

function openSessionModal(session, onDone) {
  const isEdit = Boolean(session);
  openModal({
    title: isEdit ? "Edit Session Year" : "Add Session Year",
    submitLabel: isEdit ? "Update" : "Create",
    bodyHtml: `
      <div class="field">
        <label>Session Start Date</label>
        <input class="input" type="date" name="session_start_year" required value="${esc(session?.session_start_year || "")}" />
      </div>
      <div class="field">
        <label>Session End Date</label>
        <input class="input" type="date" name="session_end_year" required value="${esc(session?.session_end_year || "")}" />
      </div>
    `,
    onSubmit: async (fd, close) => {
      const body = Object.fromEntries(fd.entries());
      if (isEdit) {
        await apiFetch(`/hod/sessions/${session.id}/`, { method: "PUT", body });
        toast("Session updated.");
      } else {
        await apiFetch("/hod/sessions/", { method: "POST", body });
        toast("Session added.");
      }
      close();
      onDone();
    },
  });
}

async function renderAttendance(container) {
  const [subRes, sesRes] = await Promise.all([apiFetch("/hod/subjects/"), apiFetch("/hod/sessions/")]);
  const subjects = subRes.items;
  const sessions = sesRes.items;

  container.innerHTML = `
    <div class="panel">
      <div class="panel-head"><h2 class="panel-title">Inspect Attendance</h2></div>
      <div class="panel-body">
        <div class="form-grid">
          <div class="field">
            <label>Subject</label>
            <select class="select" id="att-subject">
              ${subjects.map((s) => `<option value="${s.id}">${esc(s.subject_name)} (${esc(s.course_name)})</option>`).join("")}
            </select>
          </div>
          <div class="field">
            <label>Session Year</label>
            <select class="select" id="att-session">
              ${sessions.map((sy) => `<option value="${sy.id}">${esc(sy.label)}</option>`).join("")}
            </select>
          </div>
        </div>
        <button class="btn btn-primary btn-icon" id="fetch-dates-btn">${icon("calendar")} Load Dates</button>
        <div id="att-dates-area" style="margin-top:16px;"></div>
        <div id="att-students-area" style="margin-top:16px;"></div>
      </div>
    </div>
  `;

  container.querySelector("#fetch-dates-btn").addEventListener("click", async () => {
    const subjectId = container.querySelector("#att-subject").value;
    const sessionId = container.querySelector("#att-session").value;
    const datesArea = container.querySelector("#att-dates-area");
    const studentsArea = container.querySelector("#att-students-area");
    studentsArea.innerHTML = "";
    try {
      const res = await apiFetch(`/hod/attendance/?subject_id=${subjectId}&session_year_id=${sessionId}`);
      if (!res.items.length) {
        datesArea.innerHTML = `<div class="empty-state">No attendance sessions recorded for this selection.</div>`;
        return;
      }
      datesArea.innerHTML = `
        <div class="toolbar-group">
          <select class="select" id="att-date-select" style="width:auto;min-width:200px;">
            ${res.items.map((d) => `<option value="${d.id}">${esc(d.attendance_date)}</option>`).join("")}
          </select>
          <button class="btn btn-icon" id="fetch-att-students">${icon("clipboard")} View Roll</button>
        </div>
      `;
      datesArea.querySelector("#fetch-att-students").addEventListener("click", async () => {
        const attId = datesArea.querySelector("#att-date-select").value;
        const detail = await apiFetch(`/hod/attendance/${attId}/`);
        studentsArea.innerHTML = `
          <div class="table-wrap">
            <table>
              <thead>
                <tr><th>ID</th><th>Student Name</th><th>Status</th></tr>
              </thead>
              <tbody>
                ${detail.items
                  .map(
                    (st) => `
                  <tr>
                    <td class="mono">${st.student_admin_id}</td>
                    <td>${esc(st.name)}</td>
                    <td>${st.status ? `<span class="badge badge-ok">Present</span>` : `<span class="badge badge-danger">Absent</span>`}</td>
                  </tr>`
                  )
                  .join("")}
              </tbody>
            </table>
          </div>
        `;
      });
    } catch (err) {
      toast(err.message, true);
    }
  });
}

async function renderAuditLogs(container) {
  let actionFilter = "ALL";
  let statusFilter = "ALL";
  let searchQuery = "";
  let debounceTimer = null;

  container.innerHTML = `
    <div class="panel">
      <div class="panel-head">
        <h2 class="panel-title">Audit Logs (<span id="audit-count">0</span>)</h2>
        <div class="toolbar-group">
          <select class="select" id="audit-action-filter" aria-label="Filter by action" style="width:auto;">
            ${AUDIT_ACTIONS.map((a) => `<option value="${a}">${a === "ALL" ? "All Actions" : a}</option>`).join("")}
          </select>
          <select class="select" id="audit-status-filter" aria-label="Filter by status" style="width:auto;">
            ${AUDIT_STATUSES.map((s) => `<option value="${s}">${s === "ALL" ? "All Statuses" : s}</option>`).join("")}
          </select>
          <input type="search" class="input input-sm" id="audit-search" placeholder="Search actor, resource, details..." />
          <button class="btn btn-sm btn-icon" id="audit-refresh-btn">${icon("refresh")} Refresh</button>
        </div>
      </div>
      <div class="table-wrap" id="audit-table-wrap">
        <div class="empty-state">Loading audit logs...</div>
      </div>
    </div>
  `;

  const actionEl = container.querySelector("#audit-action-filter");
  const statusEl = container.querySelector("#audit-status-filter");
  const searchEl = container.querySelector("#audit-search");
  const refreshBtn = container.querySelector("#audit-refresh-btn");
  const countEl = container.querySelector("#audit-count");
  const tableWrap = container.querySelector("#audit-table-wrap");

  async function loadLogs() {
    refreshBtn.disabled = true;
    const params = new URLSearchParams();
    if (actionFilter && actionFilter !== "ALL") params.set("action", actionFilter);
    if (statusFilter && statusFilter !== "ALL") params.set("status", statusFilter);
    if (searchQuery.trim()) params.set("search", searchQuery.trim());
    params.set("limit", "100");

    try {
      const res = await apiFetch(`/hod/audit-logs/?${params.toString()}`);
      const items = res.items || [];
      countEl.textContent = String(items.length);

      tableWrap.innerHTML = `
        <table>
          <thead>
            <tr>
              <th>Time</th>
              <th>Actor</th>
              <th>Role</th>
              <th>Action</th>
              <th>Resource</th>
              <th>Status</th>
              <th>IP</th>
              <th>Details</th>
            </tr>
          </thead>
          <tbody>
            ${
              items.length
                ? items
                    .map((log) => {
                      const actorDisplay = log.actor_email
                        ? esc(log.actor_email)
                        : log.actor_id
                        ? `#${esc(log.actor_id)}`
                        : `<span class="muted">Anonymous</span>`;
                      const resourceDisplay = log.resource_type
                        ? `${esc(log.resource_type)}${log.resource_id ? ` #${esc(log.resource_id)}` : ""}`
                        : "—";
                      const roleBadge = log.actor_role
                        ? `<span class="badge badge-info">${esc(log.actor_role)}</span>`
                        : `<span class="muted">—</span>`;
                      const detailsHtml = log.details
                        ? `<div class="audit-details">${esc(log.details)}</div>`
                        : `<span class="muted">—</span>`;
                      return `
                  <tr>
                    <td class="mono muted" title="${esc(log.created_at || "")}">${esc(fmtDateTime(log.created_at))}</td>
                    <td>${actorDisplay}</td>
                    <td>${roleBadge}</td>
                    <td class="mono">${esc(log.action)}</td>
                    <td class="mono">${resourceDisplay}</td>
                    <td>${auditStatusBadge(log.status)}</td>
                    <td class="mono muted">${esc(log.ip_address || "—")}</td>
                    <td>${detailsHtml}</td>
                  </tr>`;
                    })
                    .join("")
                : `<tr><td colspan="8" class="empty-state">No audit logs match the current filters.</td></tr>`
            }
          </tbody>
        </table>
      `;
    } catch (err) {
      toast(err.message, true);
      tableWrap.innerHTML = `<div class="empty-state">${esc(err.message)}</div>`;
    } finally {
      if (document.body.contains(refreshBtn)) refreshBtn.disabled = false;
    }
  }

  actionEl.addEventListener("change", (e) => {
    actionFilter = e.target.value;
    loadLogs();
  });

  statusEl.addEventListener("change", (e) => {
    statusFilter = e.target.value;
    loadLogs();
  });

  searchEl.addEventListener("input", (e) => {
    searchQuery = e.target.value;
    clearTimeout(debounceTimer);
    debounceTimer = setTimeout(loadLogs, 220);
  });

  refreshBtn.addEventListener("click", () => {
    clearTimeout(debounceTimer);
    loadLogs();
  });

  await loadLogs();
}

async function renderLeaves(container) {
  let activeTab = "student";
  let studentLeaves = [];
  let staffLeaves = [];

  async function load() {
    const [stRes, sfRes] = await Promise.all([apiFetch("/hod/leaves/students/"), apiFetch("/hod/leaves/staff/")]);
    studentLeaves = stRes.items;
    staffLeaves = sfRes.items;
    draw();
  }

  function draw() {
    const rows = activeTab === "student" ? studentLeaves : staffLeaves;
    container.innerHTML = `
      <div class="panel">
        <div class="panel-head"><h2 class="panel-title">Leave Requests</h2></div>
        <div class="panel-body">
          <div class="tabs">
            <button class="tab-btn ${activeTab === "student" ? "active" : ""}" data-tab="student">Student Leaves (${studentLeaves.length})</button>
            <button class="tab-btn ${activeTab === "staff" ? "active" : ""}" data-tab="staff">Staff Leaves (${staffLeaves.length})</button>
          </div>
          <div class="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Applicant</th>
                  <th>Leave Date</th>
                  <th>Reason</th>
                  <th>Submitted</th>
                  <th>Status / Action</th>
                </tr>
              </thead>
              <tbody>
                ${
                  rows.length
                    ? rows
                        .map(
                          (lv) => `
                    <tr>
                      <td class="mono">${lv.id}</td>
                      <td>${esc(lv.person_name)}</td>
                      <td class="mono">${esc(lv.leave_date)}</td>
                      <td>${esc(lv.leave_message)}</td>
                      <td class="mono muted">${fmtDate(lv.created_at)}</td>
                      <td>
                        ${
                          lv.leave_status === 0
                            ? `<div class="toolbar-group" style="flex-wrap:nowrap;">
                                 <button class="btn btn-sm btn-success btn-icon" data-act="approve" data-id="${lv.id}">${icon("check")} Approve</button>
                                 <button class="btn btn-sm btn-danger btn-icon" data-act="reject" data-id="${lv.id}">${icon("x")} Reject</button>
                               </div>`
                            : leaveBadge(lv.leave_status)
                        }
                      </td>
                    </tr>`
                        )
                        .join("")
                    : `<tr><td colspan="6" class="empty-state">No leave applications.</td></tr>`
                }
              </tbody>
            </table>
          </div>
        </div>
      </div>
    `;

    container.querySelectorAll("[data-tab]").forEach((btn) => {
      btn.addEventListener("click", () => {
        activeTab = btn.dataset.tab;
        draw();
      });
    });

    container.querySelectorAll("[data-act]").forEach((btn) => {
      btn.addEventListener("click", async () => {
        const endpoint =
          activeTab === "student"
            ? `/hod/leaves/students/${btn.dataset.id}/`
            : `/hod/leaves/staff/${btn.dataset.id}/`;
        try {
          await apiFetch(endpoint, { method: "POST", body: { action: btn.dataset.act } });
          toast(`Leave ${btn.dataset.act}d.`);
          load();
        } catch (err) {
          toast(err.message, true);
        }
      });
    });
  }

  await load();
}

async function renderFeedback(container) {
  let activeTab = "student";
  let studentFb = [];
  let staffFb = [];

  async function load() {
    const [stRes, sfRes] = await Promise.all([apiFetch("/hod/feedback/students/"), apiFetch("/hod/feedback/staff/")]);
    studentFb = stRes.items;
    staffFb = sfRes.items;
    draw();
  }

  function draw() {
    const rows = activeTab === "student" ? studentFb : staffFb;
    container.innerHTML = `
      <div class="panel">
        <div class="panel-head"><h2 class="panel-title">Feedback Inbox</h2></div>
        <div class="panel-body">
          <div class="tabs">
            <button class="tab-btn ${activeTab === "student" ? "active" : ""}" data-tab="student">Students (${studentFb.length})</button>
            <button class="tab-btn ${activeTab === "staff" ? "active" : ""}" data-tab="staff">Staff (${staffFb.length})</button>
          </div>
          <div class="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>ID</th>
                  <th>From</th>
                  <th>Message</th>
                  <th>Date</th>
                  <th>Reply</th>
                </tr>
              </thead>
              <tbody>
                ${
                  rows.length
                    ? rows
                        .map(
                          (fb) => `
                    <tr>
                      <td class="mono">${fb.id}</td>
                      <td>
                        <div>${esc(fb.person_name)}</div>
                        ${fb.session_label ? `<div class="mono muted">${esc(fb.session_label)}</div>` : ""}
                      </td>
                      <td>${esc(fb.feedback)}</td>
                      <td class="mono muted">${fmtDate(fb.created_at)}</td>
                      <td>
                        ${
                          fb.feedback_reply
                            ? `<span>${esc(fb.feedback_reply)}</span>`
                            : `<button class="btn btn-sm btn-primary btn-icon" data-reply="${fb.id}">${icon("mail")} Reply</button>`
                        }
                      </td>
                    </tr>`
                        )
                        .join("")
                    : `<tr><td colspan="5" class="empty-state">No feedback messages.</td></tr>`
                }
              </tbody>
            </table>
          </div>
        </div>
      </div>
    `;

    container.querySelectorAll("[data-tab]").forEach((btn) => {
      btn.addEventListener("click", () => {
        activeTab = btn.dataset.tab;
        draw();
      });
    });

    container.querySelectorAll("[data-reply]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const fb = rows.find((x) => String(x.id) === btn.dataset.reply);
        if (!fb) return;
        openModal({
          title: `Reply to ${fb.person_name}`,
          submitLabel: "Send Reply",
          bodyHtml: `
            <p class="muted" style="margin-top:0;">"${esc(fb.feedback)}"</p>
            <div class="field">
              <label>Reply</label>
              <textarea class="textarea" name="reply" rows="4" required></textarea>
            </div>
          `,
          onSubmit: async (fd, close) => {
            const endpoint =
              activeTab === "student"
                ? `/hod/feedback/students/${fb.id}/`
                : `/hod/feedback/staff/${fb.id}/`;
            await apiFetch(endpoint, { method: "POST", body: { reply: fd.get("reply") } });
            toast("Reply sent.");
            close();
            load();
          },
        });
      });
    });
  }

  await load();
}
