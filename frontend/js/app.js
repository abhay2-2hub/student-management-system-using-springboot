import { apiFetch, clearSession, getSession, setSession } from "./api.js";
import { ADMIN_NAV, renderAdminPage } from "./pages/admin.js";
import { STAFF_NAV, renderStaffPage } from "./pages/staff.js";
import { STUDENT_NAV, renderStudentPage } from "./pages/student.js";
import { esc, toast } from "./ui.js";

const appRoot = document.getElementById("app");

const ROLE_CONFIG = {
  "1": { nav: ADMIN_NAV, render: renderAdminPage },
  "2": { nav: STAFF_NAV, render: renderStaffPage },
  "3": { nav: STUDENT_NAV, render: renderStudentPage },
};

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
          <div class="eyebrow">Open University</div>
          <h1>Student Management System</h1>
        </div>
        <form id="login-form">
          <div class="field">
            <label for="login-email">Email</label>
            <input class="input" id="login-email" name="email" type="email" required autocomplete="username" />
          </div>
          <div class="field">
            <label for="login-password">Password</label>
            <input class="input" id="login-password" name="password" type="password" required autocomplete="current-password" />
          </div>
          <button class="btn btn-primary btn-block" type="submit" id="login-submit">Sign In</button>
        </form>

        <details class="demo-box">
          <summary>Default demo accounts</summary>
          <div class="demo-list">
            <button type="button" class="demo-btn" data-email="admin@gmail.com" data-pass="admin">
              <span>HOD / Admin</span><span class="mono muted">admin@gmail.com</span>
            </button>
            <button type="button" class="demo-btn" data-email="staff@gmail.com" data-pass="staff">
              <span>Staff</span><span class="mono muted">staff@gmail.com</span>
            </button>
            <button type="button" class="demo-btn" data-email="student@gmail.com" data-pass="student">
              <span>Student</span><span class="mono muted">student@gmail.com</span>
            </button>
          </div>
        </details>
      </div>
    </div>
  `;

  appRoot.querySelectorAll(".demo-btn").forEach((btn) => {
    btn.addEventListener("click", () => {
      appRoot.querySelector("#login-email").value = btn.dataset.email;
      appRoot.querySelector("#login-password").value = btn.dataset.pass;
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
      btn.textContent = "Sign In";
    }
  });
}

async function renderProfile(container) {
  const res = await apiFetch("/me/");
  const u = res.user;
  const hasAddress = u.user_type === "2" || u.user_type === "3";

  container.innerHTML = `
    <div class="panel" style="max-width:560px;">
      <div class="panel-head"><h2 class="panel-title">Account Profile</h2></div>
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
                  <input class="input" name="address" value="${esc(u.address || "")}" />
                </div>`
              : ""
          }
          <div class="field">
            <label>New Password (leave blank to keep current)</label>
            <input class="input" type="password" name="password" autocomplete="new-password" />
          </div>
          <button class="btn btn-primary" type="submit">Update Profile</button>
        </form>
      </div>
    </div>
  `;

  container.querySelector("#profile-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    const fd = new FormData(e.target);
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

  appRoot.innerHTML = `
    <div class="shell">
      <aside class="sidebar" id="sidebar">
        <div class="brand-block">
          <div class="brand-title">Open University</div>
          <div class="brand-sub">${esc(user.role)} Portal</div>
        </div>
        ${cfg.nav
          .map(
            (g) => `
          <div class="nav-group">
            <div class="nav-label">${esc(g.group)}</div>
            ${g.items
              .map(
                (item) => `
              <button type="button" class="nav-link ${page === item.id ? "active" : ""}" data-nav="${item.id}">
                <span>${esc(item.label)}</span>
              </button>`
              )
              .join("")}
          </div>`
          )
          .join("")}
        <div class="sidebar-foot">
          <button type="button" class="nav-link ${page === "profile" ? "active" : ""}" data-nav="profile">Profile</button>
          <button type="button" class="nav-link" id="logout-btn">Sign Out</button>
        </div>
      </aside>

      <div class="main-area">
        <header class="topbar">
          <div class="topbar-left">
            <button type="button" class="menu-toggle" id="menu-toggle">Menu</button>
            <h1 class="topbar-title">${esc(title)}</h1>
          </div>
          <div class="topbar-right">
            <span class="role-tag">${esc(user.role)}</span>
            <span>${esc(user.full_name)}</span>
          </div>
        </header>
        <main class="content" id="page-content"></main>
      </div>
    </div>
  `;

  const sidebar = appRoot.querySelector("#sidebar");
  appRoot.querySelector("#menu-toggle").addEventListener("click", () => {
    sidebar.classList.toggle("open");
  });

  appRoot.querySelectorAll("[data-nav]").forEach((btn) => {
    btn.addEventListener("click", () => {
      sidebar.classList.remove("open");
      navigate(btn.dataset.nav);
    });
  });

  appRoot.querySelector("#logout-btn").addEventListener("click", () => {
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
window.addEventListener("sms:unauthorized", () => {
  toast("Session expired. Please sign in again.", true);
  renderLogin();
});

renderApp();
