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

export function toast(message, isError = false) {
  const root = document.getElementById("toast-root");
  if (!root) return;
  const item = document.createElement("div");
  item.className = `toast${isError ? " error" : ""}`;
  item.textContent = message;
  root.appendChild(item);
  setTimeout(() => item.remove(), 3200);
}

export function leaveBadge(status) {
  if (status === 1) return `<span class="badge badge-ok">Approved</span>`;
  if (status === 2) return `<span class="badge badge-danger">Rejected</span>`;
  return `<span class="badge badge-warn">Pending</span>`;
}

export function renderKpis(items) {
  return `<div class="kpi-strip">${items
    .map(
      (k) => `
    <div class="kpi-cell">
      <div class="kpi-label">${esc(k.label)}</div>
      <div class="kpi-value">${esc(k.value)}</div>
      ${k.note ? `<div class="kpi-note">${esc(k.note)}</div>` : ""}
    </div>`
    )
    .join("")}</div>`;
}

export function renderBarList(rows, maxOverride = null) {
  if (!rows.length) {
    return `<div class="empty-state">No data available yet.</div>`;
  }
  const maxVal = maxOverride || Math.max(1, ...rows.map((r) => r.value));
  return `<div class="bar-list">${rows
    .map((r) => {
      const pct = Math.min(100, Math.round((r.value / maxVal) * 100));
      return `
      <div class="bar-row">
        <div class="bar-label" title="${esc(r.label)}">${esc(r.label)}</div>
        <div class="bar-track"><div class="bar-fill ${r.tone || ""}" style="width:${pct}%"></div></div>
        <div class="bar-val">${esc(r.display ?? r.value)}</div>
      </div>`;
    })
    .join("")}</div>`;
}

export function renderStackedBarList(rows) {
  if (!rows.length) {
    return `<div class="empty-state">No records yet.</div>`;
  }
  return `<div class="bar-list">${rows
    .map((r) => {
      const total = Math.max(1, r.a + r.b);
      const aPct = Math.round((r.a / total) * 100);
      const bPct = 100 - aPct;
      return `
      <div class="bar-row">
        <div class="bar-label" title="${esc(r.label)}">${esc(r.label)}</div>
        <div class="bar-track">
          <div class="bar-fill ok" style="width:${r.a + r.b === 0 ? 0 : aPct}%"></div>
          <div class="bar-fill muted-fill" style="width:${r.a + r.b === 0 ? 0 : bPct}%"></div>
        </div>
        <div class="bar-val">${esc(r.a)}/${esc(r.a + r.b)}</div>
      </div>`;
    })
    .join("")}</div>`;
}

export function openModal({ title, bodyHtml, onMount, onSubmit, submitLabel = "Save" }) {
  const root = document.getElementById("modal-root");
  root.innerHTML = `
    <div class="modal-backdrop" id="modal-backdrop">
      <div class="modal-box" role="dialog" aria-modal="true">
        <div class="modal-head">
          <h3>${esc(title)}</h3>
          <button type="button" class="btn btn-sm" id="modal-close">Close</button>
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

  const close = () => {
    root.innerHTML = "";
  };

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
