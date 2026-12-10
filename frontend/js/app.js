import { apiFetch, clearSession, getSession, logoutSession, setSession } from "./api.js";
import { ADMIN_NAV, renderAdminPage } from "./pages/admin.js";
import { STAFF_NAV, renderStaffPage } from "./pages/staff.js";
import { STUDENT_NAV, renderStudentPage } from "./pages/student.js";
import { esc, fmtDate, fmtDateTime, icon, renderSkeleton, toast } from "./ui.js";

const appRoot = document.getElementById("app");

const ROLE_CONFIG = {
  "1": { nav: ADMIN_NAV, render: renderAdminPage },
  "2": { nav: STAFF_NAV, render: renderStaffPage },
  "3": { nav: STUDENT_NAV, render: renderStudentPage },
};

function academicCrestSvg() {
  return `
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
      <path d="M12 2 3 6.5V12c0 5.1 3.84 9.25 9 10.5 5.16-1.25 9-5.4 9-10.5V6.5L12 2Z" fill="currentColor" fill-opacity="0.14"></path>
      <path d="M12 7.5 17.5 10 12 12.5 6.5 10 12 7.5Z" fill="currentColor"></path>
      <path d="M8.5 11.4v3c0 1.05 1.57 1.9 3.5 1.9s3.5-.85 3.5-1.9v-3"></path>
      <path d="M17.5 10v3.6"></path>
    </svg>
  `;
}

function getInitials(name) {
  const parts = String(name || "")
    .trim()
    .split(/\s+/)
    .filter(Boolean);
  if (!parts.length) return "U";
  if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
  return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase();
}

function currentPageFromHash() {
  const raw = window.location.hash.replace(/^#\/?/, "").trim();
  return raw || "overview";
}

function navigate(page) {
  const next = `#/${page}`;
  if (window.location.hash === next) {
    renderApp();
  } else {
    window.location.hash = next;
  }
}

function renderLogin() {
  appRoot.innerHTML = `
    <div class="login-wrap">
      <div class="login-card">
        <div class="login-brand">
          <div class="login-crest">${academicCrestSvg()}</div>
          <div class="eyebrow">Open University</div>
          <h1>Student Management System</h1>
        </div>

        <form id="login-form">
          <div class="field">
            <label for="login-email">Email</label>
            <input class="input" id="login-email" name="email" type="email" placeholder="you@university.edu" required autocomplete="username" />
          </div>
          <div class="field">
            <label for="login-password">Password</label>
            <div class="password-wrap">
              <input class="input" id="login-password" name="password" type="password" placeholder="Enter your password" required autocomplete="current-password" />
              <button type="button" class="password-toggle" id="toggle-password" aria-label="Show password" aria-pressed="false">
                ${icon("eye")}
              </button>
            </div>
          </div>
          <button class="btn btn-primary btn-block" type="submit" id="login-submit">
            ${icon("lock")}
            <span>Sign In</span>
          </button>
        </form>

        <details class="demo-box" open>
          <summary>Default demo accounts</summary>
          <div class="demo-list">
            <button type="button" class="demo-btn" data-email="admin@gmail.com" data-pass="admin">
              <span class="badge badge-info">HOD / Admin</span>
              <span class="mono muted">admin@gmail.com</span>
            </button>
            <button type="button" class="demo-btn" data-email="staff@gmail.com" data-pass="staff">
              <span class="badge badge-ok">Staff</span>
              <span class="mono muted">staff@gmail.com</span>
            </button>
            <button type="button" class="demo-btn" data-email="student@gmail.com" data-pass="student">
              <span class="badge badge-neutral">Student</span>
              <span class="mono muted">student@gmail.com</span>
            </button>
          </div>
        </details>
      </div>
    </div>
  `;

  const passInput = appRoot.querySelector("#login-password");
  const toggleBtn = appRoot.querySelector("#toggle-password");
  toggleBtn.addEventListener("click", () => {
    const showing = passInput.type === "text";
    passInput.type = showing ? "password" : "text";
    toggleBtn.setAttribute("aria-pressed", String(!showing));
    toggleBtn.setAttribute("aria-label", showing ? "Show password" : "Hide password");
    toggleBtn.innerHTML = icon(showing ? "eye" : "eyeOff");
  });

  appRoot.querySelectorAll(".demo-btn").forEach((btn) => {
    btn.addEventListener("click", () => {
      appRoot.querySelector("#login-email").value = btn.dataset.email;
      passInput.value = btn.dataset.pass;
      appRoot.querySelector("#login-submit").focus();
    });
  });

  appRoot.querySelector("#login-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    const btn = appRoot.querySelector("#login-submit");
    const fd = new FormData(e.target);
    btn.disabled = true;
    btn.textContent = "Signing in...";
    try {
      const data = await apiFetch("/login/", {
        method: "POST",
        body: { email: fd.get("email"), password: fd.get("password") },
      });
      setSession(data);
      window.location.hash = "#/overview";
      renderApp();
    } catch (err) {
      toast(err.message, true);
      btn.disabled = false;
      btn.innerHTML = `${icon("lock")}<span>Sign In</span>`;
    }
  });
}

async function renderProfile(container) {
  container.innerHTML = `<div class="panel"><div class="panel-body">${renderSkeleton(4)}</div></div>`;
  const res = await apiFetch("/me/");
  const u = res.user;
  const hasAddress = u.user_type === "2" || u.user_type === "3";
  const addressValue = res.address ?? u.address ?? "";
  const permissions = Array.isArray(u.permissions) ? u.permissions : [];

  container.innerHTML = `
    <div class="grid-2">
      <div class="panel">
        <div class="panel-head">
          <h2 class="panel-title">Account Profile</h2>
          <span class="role-tag">${esc(u.role)}</span>
        </div>
        <div class="panel-body">
          <form id="profile-form">
            <div class="form-grid">
              <div class="field">
                <label>Username</label>
                <input class="input" value="${esc(u.username)}" disabled />
              </div>
              <div class="field">
                <label>Email</label>
                <input class="input" value="${esc(u.email)}" disabled />
              </div>
            </div>
            <div class="form-grid">
              <div class="field">
                <label>First Name</label>
                <input class="input" name="first_name" required value="${esc(u.first_name)}" />
              </div>
              <div class="field">
                <label>Last Name</label>
                <input class="input" name="last_name" required value="${esc(u.last_name)}" />
              </div>
            </div>
            ${
              hasAddress
                ? `<div class="field">
                    <label>Address</label>
                    <input class="input" name="address" value="${esc(addressValue)}" />
                  </div>`
                : ""
            }
            <div class="field">
              <label>New Password (leave blank to keep current)</label>
              <input class="input" type="password" name="password" autocomplete="new-password" />
            </div>
            <button class="btn btn-primary" type="submit" id="profile-submit">
              ${icon("check")}
              <span>Update Profile</span>
            </button>
          </form>
        </div>
      </div>

      <div class="panel">
        <div class="panel-head">
          <h2 class="panel-title" style="display:flex;align-items:center;gap:8px;">
            ${icon("shield")}
            <span>RBAC Role &amp; JWT Claims</span>
          </h2>
          <span class="badge badge-ok">Verified Session</span>
        </div>
        <div class="panel-body">
          <div style="display:flex;flex-direction:column;gap:10px;margin-bottom:18px;">
            <div style="display:flex;justify-content:space-between;align-items:center;padding-bottom:8px;border-bottom:1px solid var(--border);">
              <span class="muted">Assigned Role</span>
              <span class="badge badge-rbac">${esc(u.role || "User")}</span>
            </div>
            <div style="display:flex;justify-content:space-between;align-items:center;padding-bottom:8px;border-bottom:1px solid var(--border);">
              <span class="muted">Account ID</span>
              <span class="mono">#${esc(u.id)}</span>
            </div>
            ${
              res.course_name
                ? `<div style="display:flex;justify-content:space-between;align-items:center;padding-bottom:8px;border-bottom:1px solid var(--border);">
                    <span class="muted">Course</span>
                    <span>${esc(res.course_name)}</span>
                  </div>`
                : ""
            }
            ${
              res.session_label
                ? `<div style="display:flex;justify-content:space-between;align-items:center;padding-bottom:8px;border-bottom:1px solid var(--border);">
                    <span class="muted">Session</span>
                    <span class="mono">${esc(res.session_label)}</span>
                  </div>`
                : ""
            }
            <div style="display:flex;justify-content:space-between;align-items:center;padding-bottom:8px;border-bottom:1px solid var(--border);">
              <span class="muted">Last Login</span>
              <span class="mono muted">${fmtDateTime(u.last_login)}</span>
            </div>
            <div style="display:flex;justify-content:space-between;align-items:center;">
              <span class="muted">Date Joined</span>
              <span class="mono muted">${fmtDate(u.date_joined)}</span>
            </div>
          </div>

          <div>
            <div style="display:flex;align-items:center;justify-content:space-between;margin-bottom:10px;">
              <span class="nav-label" style="padding:0;">Granted Permissions</span>
              <span class="badge badge-neutral mono">${permissions.length}</span>
            </div>
            <div class="rbac-pill-list">
              ${
                permissions.length
                  ? permissions.map((perm) => `<span class="badge badge-rbac mono">${esc(perm)}</span>`).join("")
                  : `<span class="muted">No permission claims present.</span>`
              }
            </div>
          </div>
        </div>
      </div>
    </div>
  `;

  container.querySelector("#profile-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    const btn = container.querySelector("#profile-submit");
    const fd = new FormData(e.target);
    btn.disabled = true;
    try {
      const updated = await apiFetch("/me/", {
        method: "PUT",
        body: Object.fromEntries(fd.entries()),
      });
      setSession({ token: updated.token, user: updated.user });
      toast("Profile updated.");
      renderApp();
    } catch (err) {
      toast(err.message, true);
      if (document.body.contains(btn)) btn.disabled = false;
    }
  });
}

function pageTitleFor(navGroups, page) {
  if (page === "profile") return "Profile";
  for (const g of navGroups) {
    const found = g.items.find((i) => i.id === page);
    if (found) return found.label;
  }
  return "Dashboard";
}

async function renderApp() {
  const session = getSession();
  if (!session?.token || !session?.user) {
    renderLogin();
    return;
  }

  const user = session.user;
  const cfg = ROLE_CONFIG[String(user.user_type)];
  if (!cfg) {
    clearSession();
    renderLogin();
    return;
  }

  const page = currentPageFromHash();
  const title = pageTitleFor(cfg.nav, page);
  const displayName = user.full_name || user.username || user.email || "User";
  const initials = getInitials(displayName);

  appRoot.innerHTML = `
    <div class="shell">
      <div class="sidebar-backdrop" id="sidebar-backdrop"></div>
      <aside class="sidebar" id="sidebar">
        <div class="brand-block">
          <div class="brand-logo">${academicCrestSvg()}</div>
          <div>
            <div class="brand-title">Open University</div>
            <div class="brand-sub">${esc(user.role)} Portal</div>
          </div>
        </div>
        ${cfg.nav
          .map(
            (g) => `
          <div class="nav-group">
            <div class="nav-label">${esc(g.group)}</div>
            ${g.items
              .map(
                (item) => `
              <button type="button" class="nav-link ${page === item.id ? "active" : ""}" data-nav="${esc(item.id)}">
                ${item.icon ? icon(item.icon, "nav-icon") : ""}<span>${esc(item.label)}</span>
              </button>`
              )
              .join("")}
          </div>`
          )
          .join("")}
        <div class="sidebar-foot">
          <button type="button" class="nav-link ${page === "profile" ? "active" : ""}" data-nav="profile">
            ${icon("user", "nav-icon")}<span>Profile</span>
          </button>
          <button type="button" class="nav-link" id="logout-btn">
            ${icon("logout", "nav-icon")}<span>Sign Out</span>
          </button>
        </div>
      </aside>

      <div class="main-area">
        <header class="topbar">
          <div class="topbar-left">
            <button type="button" class="menu-toggle" id="menu-toggle" aria-label="Toggle navigation">
              ${icon("menu")}<span>Menu</span>
            </button>
            <h1 class="topbar-title">${esc(title)}</h1>
          </div>
          <div class="topbar-right">
            <span class="role-tag">${esc(user.role)}</span>
            <div class="user-chip">
              <span class="user-avatar" aria-hidden="true">${esc(initials)}</span>
              <span>${esc(displayName)}</span>
            </div>
          </div>
        </header>
        <main class="content" id="page-content"></main>
      </div>
    </div>
  `;

  const sidebar = appRoot.querySelector("#sidebar");
  const backdrop = appRoot.querySelector("#sidebar-backdrop");
  const closeMobileSidebar = () => {
    sidebar.classList.remove("open");
    backdrop.classList.remove("open");
  };

  appRoot.querySelector("#menu-toggle").addEventListener("click", () => {
    const opening = !sidebar.classList.contains("open");
    sidebar.classList.toggle("open", opening);
    backdrop.classList.toggle("open", opening);
  });

  backdrop.addEventListener("click", closeMobileSidebar);

  appRoot.querySelectorAll("[data-nav]").forEach((btn) => {
    btn.addEventListener("click", () => {
      closeMobileSidebar();
      navigate(btn.dataset.nav);
    });
  });

  appRoot.querySelector("#logout-btn").addEventListener("click", async (e) => {
    const btn = e.currentTarget;
    btn.disabled = true;
    await logoutSession();
    clearSession();
    window.location.hash = "";
    renderLogin();
  });

  const content = appRoot.querySelector("#page-content");
  try {
    if (page === "profile") {
      await renderProfile(content);
    } else {
      await cfg.render(page, content, navigate);
    }
  } catch (err) {
    content.innerHTML = `<div class="panel"><div class="panel-body empty-state">${esc(err.message)}</div></div>`;
  }
}

window.addEventListener("hashchange", renderApp);
window.matchMedia("(min-width: 901px)").addEventListener("change", (ev) => {
  if (ev.matches) {
    document.getElementById("sidebar")?.classList.remove("open");
    document.getElementById("sidebar-backdrop")?.classList.remove("open");
  }
});
window.addEventListener("sms:unauthorized", () => {
  toast("Session expired. Please sign in again.", true);
  renderLogin();
});

renderApp();
