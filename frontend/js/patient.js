async function initPatientDashboard(){
  if (!await requireRole("PATIENT")) return;
  const list = await apiRequest("/complaints/my");
  const n = s => list.filter(c => c.status === s).length;
  document.getElementById("kpis").innerHTML = kpi("Total complaints", list.length) + kpi("Pending", n("PENDING")) + kpi("In progress", n("IN_PROGRESS")) + kpi("Resolved", n("RESOLVED"));
  document.getElementById("rows").innerHTML = list.slice(0, 10).map(c => `<tr><td>${esc(c.trackingId)}</td><td>${esc(c.subject)}</td><td>${badge(c.status)}</td><td>${fmtDate(c.createdAt)}</td>
    <td><a href="/patient/track-complaint.html?id=${encodeURIComponent(c.trackingId)}">Track</a></td></tr>`).join("") || `<tr><td colspan="5" class="muted">No complaints yet.</td></tr>`;
}

async function loadDepartments(select){
  const deps = await apiRequest("/departments");
  select.insertAdjacentHTML("beforeend", options(deps, "id", "departmentName"));
}

async function initComplaintForm(){
  if (!await requireRole("PATIENT")) return;
  const form = document.getElementById("complaintForm");
  form.category.insertAdjacentHTML("beforeend", CATEGORIES.map(c => `<option>${esc(c)}</option>`).join(""));
  await loadDepartments(form.departmentId);
  bindForm(form, async d => {
    const r = await apiRequest("/complaints", {method:"POST", body:JSON.stringify({
      departmentId: d.departmentId ? Number(d.departmentId) : null, category:d.category, subject:d.subject, description:d.description})});
    form.reset();
    const el = document.getElementById("result");
    el.hidden = false;
    el.innerHTML = `<h2>Complaint submitted</h2><p>Your tracking ID is <strong>${esc(r.trackingId)}</strong>. Keep it for reference.</p>
      <a class="btn" href="/patient/track-complaint.html?id=${encodeURIComponent(r.trackingId)}">Track this complaint</a>`;
    el.scrollIntoView({behavior:"smooth"});
  });
}

async function initFeedbackForm(){
  if (!await requireRole("PATIENT")) return;
  const form = document.getElementById("feedbackForm");
  await loadDepartments(form.departmentId);
  bindForm(form, async d => {
    await apiRequest("/feedback", {method:"POST", body:JSON.stringify({
      departmentId: d.departmentId ? Number(d.departmentId) : null, rating: d.rating ? Number(d.rating) : null, comments:d.comments})});
    form.reset();
    showMsg("msg", "Thank you! Your feedback has been recorded.", "success");
  });
}

async function initTrack(){
  if (!await requireRole("PATIENT")) return;
  const input = document.getElementById("tid"), out = document.getElementById("detail");
  async function load(id){
    showMsg("msg", ""); out.innerHTML = "";
    try {
      const c = await apiRequest("/complaints/track/" + encodeURIComponent(id));
      out.innerHTML = `<div class="card"><h2>${esc(c.subject)}</h2>
        <p>${badge(c.status)} <span class="muted">${esc(c.trackingId)} · ${esc(c.category)} · ${esc(c.department || "Department not yet assigned")}</span></p>
        <p class="pre">${esc(c.description)}</p><h3>Progress</h3>${timeline(c)}</div>`;
    } catch (e) { showMsg("msg", e.status === 404 ? "No complaint of yours matches that tracking ID." : e.message); }
  }
  document.getElementById("trackForm").addEventListener("submit", e => { e.preventDefault(); if (input.value.trim()) load(input.value.trim()); });
  const id = new URLSearchParams(location.search).get("id");
  if (id){ input.value = id; load(id); }
}
