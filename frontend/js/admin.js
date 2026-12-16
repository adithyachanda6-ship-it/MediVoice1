// ---- complaint detail dialog (shared by admin and staff) ----
async function openDetail(id, role, refresh){
  const dlg = document.getElementById("detail");
  const c = await apiRequest("/complaints/" + id);
  const statuses = role === "ADMIN" ? ["PENDING","IN_PROGRESS","RESOLVED","REJECTED"] : ["IN_PROGRESS","RESOLVED"];
  let assign = "";
  if (role === "ADMIN"){
    const [deps, staff] = await Promise.all([apiRequest("/departments"), apiRequest("/admin/staff")]);
    assign = `<h3>Assign</h3><form id="assignForm" class="inline">
      <select name="departmentId" aria-label="Department">${options(deps, "id", "departmentName", c.departmentId, "Department…")}</select>
      <select name="staffId" aria-label="Staff member">${options(staff, "id", "fullName", c.assignedToId, "Staff member…")}</select>
      <button class="btn small" type="submit">Assign</button></form>`;
  }
  dlg.innerHTML = `<div class="inline"><h2 style="flex:1">${esc(c.subject)}</h2><button class="btn secondary small" id="closeDlg">Close</button></div>
    <p>${badge(c.status)} <span class="muted">${esc(c.trackingId)} · ${esc(c.category)} · ${esc(c.department || "No department")} · Assigned: ${esc(c.assignedTo || "nobody")}</span></p>
    <p class="muted">From ${esc(c.patientName)} on ${fmtDate(c.createdAt)}</p><p class="pre">${esc(c.description)}</p>
    <p class="msg error" id="dmsg" hidden></p>
    ${assign}
    <h3>Update status</h3><form id="statusForm" class="inline">
      <select name="status" aria-label="Status">${statuses.map(s => `<option value="${s}"${s === c.status ? " selected" : ""}>${STATUS_LABEL[s]}</option>`).join("")}</select>
      <input name="remarks" placeholder="Remark (required if rejecting)" maxlength="500" aria-label="Remark">
      <button class="btn small" type="submit">Update</button></form>
    <h3>Respond to patient</h3><form id="respForm"><textarea name="message" maxlength="2000" aria-label="Response" required></textarea>
      <button class="btn small" type="submit" style="margin-top:.5rem">Send response</button></form>
    <h3>History</h3>${timeline(c)}`;
  const run = (formId, fn) => {
    const f = dlg.querySelector("#" + formId); if (!f) return;
    f.addEventListener("submit", async e => {
      e.preventDefault();
      try { await fn(Object.fromEntries(new FormData(f))); await openDetail(id, role, refresh); refresh(); }
      catch (err) { showMsg("dmsg", err.message); }
    });
  };
  const statusPath = (role === "ADMIN" ? "/admin" : "/staff") + "/complaints/" + id + "/status";
  run("assignForm", d => apiRequest("/admin/complaints/" + id + "/assign", {method:"PUT", body:JSON.stringify({departmentId:d.departmentId ? Number(d.departmentId) : null, staffId:d.staffId ? Number(d.staffId) : null})}));
  run("statusForm", d => apiRequest(statusPath, {method:"PUT", body:JSON.stringify({status:d.status, remarks:d.remarks})}));
  run("respForm", d => apiRequest("/complaints/" + id + "/responses", {method:"POST", body:JSON.stringify({message:d.message})}));
  dlg.querySelector("#closeDlg").onclick = () => dlg.close();
  if (!dlg.open) dlg.showModal();
}

function complaintRows(list, withPatient){
  return list.map(c => `<tr><td>${esc(c.trackingId)}</td><td>${esc(c.subject)}<br><span class="muted">${esc(c.category)}</span></td>
    ${withPatient ? `<td>${esc(c.department || "—")}</td><td>${esc(c.assignedTo || "—")}</td>` : ""}
    <td>${badge(c.status)}</td><td>${fmtDate(c.createdAt)}</td><td><button class="btn small" data-open="${c.id}">Open</button></td></tr>`).join("")
    || `<tr><td colspan="7" class="muted">No complaints found.</td></tr>`;
}

async function initAdminDashboard(){
  if (!await requireRole("ADMIN")) return;
  const r = await apiRequest("/admin/reports");
  document.getElementById("kpis").innerHTML = kpi("Total complaints", r.totalComplaints) + kpi("Pending", r.byStatus.PENDING) +
    kpi("In progress", r.byStatus.IN_PROGRESS) + kpi("Resolved", r.byStatus.RESOLVED) + kpi("Average rating", r.totalFeedback ? r.averageRating + " / 5" : "—");
  document.getElementById("byStatus").innerHTML = bars(r.byStatus);
  document.getElementById("byDept").innerHTML = bars(r.byDepartment);
}

async function initAdminComplaints(){
  if (!await requireRole("ADMIN")) return;
  const form = document.getElementById("filters"), rows = document.getElementById("rows");
  let page = 0;
  form.category.insertAdjacentHTML("beforeend", CATEGORIES.map(c => `<option>${esc(c)}</option>`).join(""));
  form.departmentId.insertAdjacentHTML("beforeend", options(await apiRequest("/departments"), "id", "departmentName"));
  async function load(){
    const p = new URLSearchParams({page, size:10});
    for (const [k, v] of new FormData(form)) if (v) p.set(k, v);
    const r = await apiRequest("/admin/complaints?" + p);
    rows.innerHTML = complaintRows(r.content, true);
    document.getElementById("pageInfo").textContent = `Page ${r.page + 1} of ${Math.max(r.totalPages, 1)} · ${r.totalElements} total`;
    document.getElementById("prev").disabled = r.page <= 0;
    document.getElementById("next").disabled = r.page + 1 >= r.totalPages;
  }
  form.addEventListener("submit", e => { e.preventDefault(); page = 0; load(); });
  document.getElementById("prev").onclick = () => { page--; load(); };
  document.getElementById("next").onclick = () => { page++; load(); };
  rows.addEventListener("click", e => { const id = e.target.dataset.open; if (id) openDetail(id, "ADMIN", load); });
  load();
}

async function initAdminFeedback(){
  if (!await requireRole("ADMIN")) return;
  const list = await apiRequest("/admin/feedback");
  document.getElementById("rows").innerHTML = list.map(f => `<tr><td>${fmtDate(f.createdAt)}</td><td>${esc(f.patientName)}</td><td>${esc(f.department)}</td>
    <td><span aria-label="${f.rating} out of 5">${"★".repeat(f.rating)}${"☆".repeat(5 - f.rating)}</span> ${f.rating}/5</td><td>${esc(f.comments || "")}</td></tr>`).join("")
    || `<tr><td colspan="5" class="muted">No feedback yet.</td></tr>`;
}

async function initAdminReports(){
  if (!await requireRole("ADMIN")) return;
  const r = await apiRequest("/admin/reports");
  document.getElementById("byStatus").innerHTML = bars(r.byStatus);
  document.getElementById("byDept").innerHTML = bars(r.byDepartment);
  document.getElementById("ratings").innerHTML = r.ratingByDepartment.map(x => `<tr><td>${esc(x.department)}</td><td>${x.average} / 5</td><td>${x.count}</td></tr>`).join("")
    || `<tr><td colspan="3" class="muted">No feedback yet.</td></tr>`;
}

async function initStaffDashboard(){
  if (!await requireRole("STAFF")) return;
  const rows = document.getElementById("rows");
  async function load(){ rows.innerHTML = complaintRows(await apiRequest("/staff/complaints"), false); }
  rows.addEventListener("click", e => { const id = e.target.dataset.open; if (id) openDetail(id, "STAFF", load); });
  load();
}
