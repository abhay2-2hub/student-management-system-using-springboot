export function esc(value) {
  if (value === null || value === undefined) return "";
  return String(value)
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

export function fmtDate(iso) {
  if (!iso) return "—";
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return String(iso);
  return d.toLocaleDateString(undefined, { year: "numeric", month: "short", day: "numeric" });
}

export function fmtDateTime(iso) {
  if (!iso) return "—";
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return String(iso);
  return d.toLocaleString(undefined, {
    year: "numeric",
    month: "short",
    day: "numeric",
    hour: "2-digit",
    minute: "2-digit",
  });
}

const ICONS = {
  dashboard: `<rect x="3" y="3" width="7" height="9" rx="1.5"></rect><rect x="14" y="3" width="7" height="5" rx="1.5"></rect><rect x="14" y="12" width="7" height="9" rx="1.5"></rect><rect x="3" y="16" width="7" height="5" rx="1.5"></rect>`,
  users: `<path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2"></path><circle cx="9" cy="7" r="4"></circle><path d="M22 21v-2a4 4 0 0 0-3-3.87"></path><path d="M16 3.13a4 4 0 0 1 0 7.75"></path>`,
  user: `<path d="M19 21v-2a4 4 0 0 0-4-4H9a4 4 0 0 0-4 4v2"></path><circle cx="12" cy="7" r="4"></circle>`,
  book: `<path d="M4 19.5v-15A2.5 2.5 0 0 1 6.5 2H20v20H6.5a2.5 2.5 0 0 1 0-5H20"></path>`,
  layers: `<polygon points="12 2 2 7 12 12 22 7 12 2"></polygon><polyline points="2 17 12 22 22 17"></polyline><polyline points="2 12 12 17 22 12"></polyline>`,
  calendar: `<rect x="3" y="4" width="18" height="18" rx="2"></rect><line x1="16" y1="2" x2="16" y2="6"></line><line x1="8" y1="2" x2="8" y2="6"></line><line x1="3" y1="10" x2="21" y2="10"></line>`,
  clipboard: `<rect x="8" y="2" width="8" height="4" rx="1"></rect><path d="M16 4h2a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2h2"></path><path d="M9 12h6"></path><path d="M9 16h6"></path>`,
  checkSquare: `<polyline points="9 11 12 14 22 4"></polyline><path d="M21 12v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h11"></path>`,
  award: `<circle cx="12" cy="8" r="6"></circle><path d="M15.477 12.89 17 22l-5-3-5 3 1.523-9.11"></path>`,
  mail: `<rect x="2" y="4" width="20" height="16" rx="2"></rect><path d="m22 7-8.97 5.7a1.94 1.94 0 0 1-2.06 0L2 7"></path>`,
  shield: `<path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"></path>`,
  activity: `<polyline points="22 12 18 12 15 21 9 3 6 12 2 12"></polyline>`,
  plus: `<line x1="12" y1="5" x2="12" y2="19"></line><line x1="5" y1="12" x2="19" y2="12"></line>`,
  edit: `<path d="M11 4H4a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-7"></path><path d="M18.5 2.5a2.121 2.121 0 0 1 3 3L12 15l-4 1 1-4 9.5-9.5z"></path>`,
  trash: `<polyline points="3 6 5 6 21 6"></polyline><path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"></path>`,
  search: `<circle cx="11" cy="11" r="8"></circle><line x1="21" y1="21" x2="16.65" y2="16.65"></line>`,
  logout: `<path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"></path><polyline points="16 17 21 12 16 7"></polyline><line x1="21" y1="12" x2="9" y2="12"></line>`,
  menu: `<line x1="3" y1="6" x2="21" y2="6"></line><line x1="3" y1="12" x2="21" y2="12"></line><line x1="3" y1="18" x2="21" y2="18"></line>`,
  close: `<line x1="18" y1="6" x2="6" y2="18"></line><line x1="6" y1="6" x2="18" y2="18"></line>`,
  eye: `<path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"></path><circle cx="12" cy="12" r="3"></circle>`,
  eyeOff: `<path d="M17.94 17.94A10.07 10.07 0 0 1 12 20c-7 0-11-8-11-8a18.45 18.45 0 0 1 5.06-5.94"></path><path d="M9.9 4.24A9.12 9.12 0 0 1 12 4c7 0 11 8 11 8a18.5 18.5 0 0 1-2.16 3.19"></path><line x1="1" y1="1" x2="23" y2="23"></line>`,
  check: `<polyline points="20 6 9 17 4 12"></polyline>`,
  x: `<line x1="18" y1="6" x2="6" y2="18"></line><line x1="6" y1="6" x2="18" y2="18"></line>`,
  lock: `<rect x="3" y="11" width="18" height="11" rx="2" ry="2"></rect><path d="M7 11V7a5 5 0 0 1 10 0v4"></path>`,
  refresh: `<polyline points="23 4 23 10 17 10"></polyline><path d="M20.49 15a9 9 0 1 1-2.12-9.36L23 10"></path>`,
  sparkles: `<path d="m12 3-1.912 5.813a2 2 0 0 1-1.275 1.275L3 12l5.813 1.912a2 2 0 0 1 1.275 1.275L12 21l1.912-5.813a2 2 0 0 1 1.275-1.275L21 12l-5.813-1.912a2 2 0 0 1-1.275-1.275L12 3Z"></path><path d="M5 3v4"></path><path d="M19 17v4"></path><path d="M3 5h4"></path><path d="M17 19h4"></path>`,
};

export function icon(name, cls = "") {
  const body = ICONS[name];
  if (!body) return "";
  const classes = ["ui-icon", cls].filter(Boolean).join(" ");
  return `<svg class="${esc(classes)}" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.85" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${body}</svg>`;
}

export function toast(message, isError = false) {
  const root = document.getElementById("toast-root");
  if (!root) return;
  const item = document.createElement("div");
  item.className = `toast${isError ? " error" : ""}`;
  item.textContent = message;
  root.appendChild(item);
  setTimeout(() => item.remove(), 3400);
}

export function leaveBadge(status) {
  if (status === 1) return `<span class="badge badge-ok">Approved</span>`;
  if (status === 2) return `<span class="badge badge-danger">Rejected</span>`;
  return `<span class="badge badge-warn">Pending</span>`;
}

export function renderKpis(items) {
  return `<div class="kpi-strip">${items
    .map((k) => {
      const iconSvg = k.icon ? icon(k.icon) : "";
      const toneStyle =
        k.tone === "ok"
          ? ' style="background: var(--grad-ok);"'
          : k.tone === "warn"
            ? ' style="background: linear-gradient(135deg, #b45309 0%, #f59e0b 100%);"'
            : k.tone === "danger"
              ? ' style="background: linear-gradient(135deg, #b91c1c 0%, #ef4444 100%);"'
              : "";
      const headHtml = iconSvg
        ? `<div class="kpi-head-row">
            <div class="kpi-label">${esc(k.label)}</div>
            <span class="kpi-icon${k.tone ? ` tone-${esc(k.tone)}` : ""}"${toneStyle}>${iconSvg}</span>
          </div>`
        : `<div class="kpi-label">${esc(k.label)}</div>`;
      return `
    <div class="kpi-cell${k.tone ? ` kpi-${esc(k.tone)}` : ""}">
      ${headHtml}
      <div class="kpi-value">${esc(k.value)}</div>
      ${k.note ? `<div class="kpi-note">${esc(k.note)}</div>` : ""}
    </div>`;
    })
    .join("")}</div>`;
}

export function renderBarList(rows, maxOverride = null) {
  if (!rows.length) {
    return `<div class="empty-state">No data available yet.</div>`;
  }
  const maxVal = maxOverride || Math.max(1, ...rows.map((r) => Number(r.value) || 0));
  const total = rows.reduce((sum, r) => sum + (Number(r.value) || 0), 0);
  return `<div class="bar-list">${rows
    .map((r) => {
      const val = Number(r.value) || 0;
      const pct = Math.min(100, Math.max(0, Math.round((val / maxVal) * 100)));
      const sharePct = total > 0 ? Math.round((val / total) * 100) : 0;
      const displayVal = r.display ?? r.value;
      const pctLine =
        r.pct !== undefined
          ? `<div style="font-size:10.5px;font-weight:500;opacity:0.8;">${esc(r.pct)}%</div>`
          : r.display === undefined && total > 0
            ? `<div style="font-size:10.5px;font-weight:500;opacity:0.8;">${sharePct}%</div>`
            : "";
      return `
      <div class="bar-row">
        <div class="bar-label" title="${esc(r.label)}">${esc(r.label)}</div>
        <div class="bar-track" title="${esc(r.label)}: ${esc(displayVal)} (${pct}%)"><div class="bar-fill ${esc(r.tone || "")}" style="width:${pct}%"></div></div>
        <div class="bar-val"><div>${esc(displayVal)}</div>${pctLine}</div>
      </div>`;
    })
    .join("")}</div>`;
}

export function renderStackedBarList(rows, legendA = "Present", legendB = "Absent / Leave") {
  if (!rows.length) {
    return `<div class="empty-state">No records yet.</div>`;
  }
  const hasLegend = Boolean(legendA || legendB);
  const legendHtml = hasLegend
    ? `<div class="chart-legend">
        ${legendA ? `<span class="chart-legend-item"><span class="chart-swatch ok"></span>${esc(legendA)}</span>` : ""}
        ${legendB ? `<span class="chart-legend-item"><span class="chart-swatch muted-fill"></span>${esc(legendB)}</span>` : ""}
      </div>`
    : "";

  return `<div class="bar-list">${rows
    .map((r) => {
      const a = Number(r.a) || 0;
      const b = Number(r.b) || 0;
      const sum = a + b;
      const total = Math.max(1, sum);
      const aPct = sum === 0 ? 0 : Math.round((a / total) * 100);
      const bPct = sum === 0 ? 0 : 100 - aPct;
      return `
      <div class="bar-row">
        <div class="bar-label" title="${esc(r.label)}">${esc(r.label)}</div>
        <div class="bar-track" title="${esc(legendA)}: ${aPct}%">
          <div class="bar-fill ok" style="width:${sum === 0 ? 0 : aPct}%"></div>
          <div class="bar-fill muted-fill" style="width:${sum === 0 ? 0 : bPct}%"></div>
        </div>
        <div class="bar-val"><div>${esc(a)}/${esc(sum)}</div><div style="font-size:10.5px;font-weight:500;opacity:0.8;">${aPct}%</div></div>
      </div>`;
    })
    .join("")}</div>${legendHtml}`;
}

export function openModal({ title, bodyHtml, onMount, onSubmit, submitLabel = "Save" }) {
  const root = document.getElementById("modal-root");
  if (!root) return;
  root.innerHTML = `
    <div class="modal-backdrop" id="modal-backdrop">
      <div class="modal-box" role="dialog" aria-modal="true">
        <div class="modal-head">
          <h3>${esc(title)}</h3>
          <button type="button" class="btn btn-sm btn-icon" id="modal-close" aria-label="Close">${icon("close")}</button>
        </div>
        <form id="modal-form">
          <div class="modal-body">${bodyHtml}</div>
          <div class="modal-foot">
            <button type="button" class="btn" id="modal-cancel">Cancel</button>
            <button type="submit" class="btn btn-primary">${esc(submitLabel)}</button>
          </div>
        </form>
      </div>
    </div>
  `;

  const onKeyDown = (e) => {
    if (e.key === "Escape") close();
  };

  const close = () => {
    document.removeEventListener("keydown", onKeyDown);
    root.innerHTML = "";
  };

  document.addEventListener("keydown", onKeyDown);
  root.querySelector("#modal-close").addEventListener("click", close);
  root.querySelector("#modal-cancel").addEventListener("click", close);
  root.querySelector("#modal-backdrop").addEventListener("click", (e) => {
    if (e.target.id === "modal-backdrop") close();
  });

  if (onMount) onMount(root);

  root.querySelector("#modal-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    const btn = root.querySelector('button[type="submit"]');
    btn.disabled = true;
    try {
      await onSubmit(new FormData(e.target), close);
    } catch (err) {
      toast(err.message, true);
    } finally {
      if (document.body.contains(btn)) btn.disabled = false;
    }
  });
}

export function confirmModal({ title = "Confirm Action", message, confirmLabel = "Confirm", danger = true }) {
  const root = document.getElementById("modal-root");
  if (!root) return Promise.resolve(false);

  return new Promise((resolve) => {
    let settled = false;
    const finish = (result) => {
      if (settled) return;
      settled = true;
      document.removeEventListener("keydown", onKeyDown);
      root.innerHTML = "";
      resolve(result);
    };

    const onKeyDown = (e) => {
      if (e.key === "Escape") finish(false);
    };

    root.innerHTML = `
      <div class="modal-backdrop" id="modal-backdrop">
        <div class="modal-box" role="alertdialog" aria-modal="true" style="max-width:420px;">
          <div class="modal-head">
            <h3>${esc(title)}</h3>
            <button type="button" class="btn btn-sm btn-icon" id="modal-close" aria-label="Close">${icon("close")}</button>
          </div>
          <div class="modal-body">
            <p style="margin:0;color:var(--ink-secondary);line-height:1.55;">${esc(message)}</p>
          </div>
          <div class="modal-foot">
            <button type="button" class="btn" id="modal-cancel">Cancel</button>
            <button type="button" class="btn ${danger ? "btn-danger" : "btn-primary"}" id="modal-confirm">${esc(confirmLabel)}</button>
          </div>
        </div>
      </div>
    `;

    document.addEventListener("keydown", onKeyDown);
    root.querySelector("#modal-close").addEventListener("click", () => finish(false));
    root.querySelector("#modal-cancel").addEventListener("click", () => finish(false));
    root.querySelector("#modal-confirm").addEventListener("click", () => finish(true));
    root.querySelector("#modal-backdrop").addEventListener("click", (e) => {
      if (e.target.id === "modal-backdrop") finish(false);
    });
  });
}

export function renderSkeleton(rows = 3) {
  const count = Math.max(1, Number(rows) || 3);
  const widths = ["88%", "72%", "94%", "64%", "80%"];
  return `
    <div style="display:flex;flex-direction:column;gap:10px;" aria-busy="true" aria-label="Loading">
      ${Array.from({ length: count }, (_, i) => {
        const w = widths[i % widths.length];
        return `<div class="skeleton" style="width:${w};height:16px;"></div>`;
      }).join("")}
    </div>
  `;
}
