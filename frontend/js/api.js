// Shared helpers: API client, auth guard, navigation, rendering utilities.
const API_BASE = "/api";
const CATEGORIES = ["Doctor behaviour","Nursing services","Hospital cleanliness","Waiting time","Billing and payments","Pharmacy services","Laboratory services","Other"];
const STATUS_LABEL = {PENDING:"Pending",IN_PROGRESS:"In progress",RESOLVED:"Resolved",REJECTED:"Rejected"};
const HOME = {PATIENT:"/patient/dashboard.html",ADMIN:"/admin/dashboard.html",STAFF:"/staff/dashboard.html"};
const NAV = {
  PATIENT:[["Dashboard","/patient/dashboard.html"],["Submit complaint","/patient/complaint.html"],["Feedback","/patient/feedback.html"],["Track","/patient/track-complaint.html"]],
  ADMIN:[["Dashboard","/admin/dashboard.html"],["Complaints","/admin/complaints.html"],["Feedback","/admin/feedback.html"],["Reports","/admin/reports.html"]],
  STAFF:[["My queue","/staff/dashboard.html"]]
};

function getCookie(name){
  const m = document.cookie.match(new RegExp("(?:^|; )" + name + "=([^;]*)"));
  return m ? decodeURIComponent(m[1]) : null;
}

async function apiRequest(path, options = {}){
  const method = (options.method || "GET").toUpperCase();
  const headers = {"Content-Type":"application/json", ...(options.headers || {})};
  if (method !== "GET"){
    let token = getCookie("XSRF-TOKEN");
    if (!token){ await fetch(API_BASE + "/csrf", {credentials:"include"}); token = getCookie("XSRF-TOKEN"); }
    if (token) headers["X-XSRF-TOKEN"] = token;
  }
  const res = await fetch(API_BASE + path, {credentials:"include", ...options, headers});
  const text = await res.text();
  let body = null;
  if (text){ try { body = JSON.parse(text); } catch { body = text; } }
  if (!res.ok){
    const err = new Error((body && body.message) || ("Request failed (" + res.status + ")"));
    err.status = res.status; err.errors = (body && body.errors) || {};
    throw err;
  }
  return body;
}

function esc(s){
  return String(s ?? "").replace(/[&<>"']/g, c => ({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;"}[c]));
}
function fmtDate(s){ return s ? new Date(s).toLocaleString([], {dateStyle:"medium", timeStyle:"short"}) : ""; }
function badge(s){ return `<span class="badge ${String(s).toLowerCase()}">${esc(STATUS_LABEL[s] || s)}</span>`; }
function kpi(label, value){ return `<div class="card"><div class="kpi-value">${esc(value)}</div><div class="kpi-label">${esc(label)}</div></div>`; }
function options(items, valueKey, labelKey, selected, blank){
  return (blank !== undefined ? `<option value="">${esc(blank)}</option>` : "") +
    items.map(i => `<option value="${esc(i[valueKey])}"${String(i[valueKey]) === String(selected) ? " selected" : ""}>${esc(i[labelKey])}</option>`).join("");
}
function showMsg(id, text, type = "error"){
  const el = document.getElementById(id); if (!el) return;
  el.className = "msg " + type; el.textContent = text || ""; el.hidden = !text;
}
function showFieldErrors(form, errors){
  form.querySelectorAll(".field-error").forEach(e => e.textContent = "");
  Object.entries(errors || {}).forEach(([k, v]) => { const el = form.querySelector(`[data-error-for="${k}"]`); if (el) el.textContent = v; });
}
function bindForm(form, handler){
  form.addEventListener("submit", async e => {
    e.preventDefault();
    const btn = form.querySelector("button[type=submit]");
    btn.disabled = true; showMsg("msg", ""); showFieldErrors(form, {});
    try { await handler(Object.fromEntries(new FormData(form))); }
    catch (err) { showMsg("msg", err.message); showFieldErrors(form, err.errors); }
    finally { btn.disabled = false; }
  });
}
function bars(obj){
  const max = Math.max(1, ...Object.values(obj));
  return Object.entries(obj).map(([k, v]) => `<div class="bar-row"><span>${esc(STATUS_LABEL[k] || k)}</span><div class="bar"><span style="width:${v / max * 100}%"></span></div><strong>${v}</strong></div>`).join("") || '<p class="muted">No data yet.</p>';
}
function timeline(c){
  const items = [
    ...c.history.map(h => ({d:h.createdAt, t: h.oldStatus === h.newStatus ? "Update" : (h.oldStatus ? (STATUS_LABEL[h.oldStatus] + " → ") : "") + STATUS_LABEL[h.newStatus], x:h.remarks, w:h.changedBy})),
    ...c.responses.map(r => ({d:r.createdAt, t:"Response from " + r.responder, x:r.message}))
  ].sort((a, b) => new Date(a.d) - new Date(b.d));
  return `<ol class="timeline">` + items.map(i => `<li><strong>${esc(i.t)}</strong><time>${fmtDate(i.d)}</time>${i.x ? `<p>${esc(i.x)}</p>` : ""}</li>`).join("") + `</ol>`;
}

async function logout(){
  try { await apiRequest("/auth/logout", {method:"POST"}); } catch {}
  location.href = "/login.html";
}
function renderNav(user){
  const here = location.pathname;
  document.getElementById("nav").innerHTML = `<header class="top"><div class="bar">
    <a class="brand" href="/">MediVoice</a>
    <nav class="links" aria-label="Main">${NAV[user.role].map(([l, h]) => `<a href="${h}"${h === here ? ' class="active" aria-current="page"' : ""}>${l}</a>`).join("")}</nav>
    <span class="who">${esc(user.fullName)} · ${esc(user.role.toLowerCase())}</span>
    <button class="btn secondary small" id="logoutBtn">Sign out</button></div></header>`;
  document.getElementById("logoutBtn").onclick = logout;
}
async function requireRole(role){
  let me;
  try { me = await apiRequest("/auth/me"); } catch { location.href = "/login.html"; return null; }
  if (me.role !== role){ location.href = HOME[me.role]; return null; }
  renderNav(me);
  return me;
}
