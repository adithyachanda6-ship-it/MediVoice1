function initLogin(){
  const form = document.getElementById("loginForm");
  if (new URLSearchParams(location.search).get("registered")) showMsg("msg", "Account created. Please sign in.", "success");
  bindForm(form, async d => {
    const me = await apiRequest("/auth/login", {method:"POST", body:JSON.stringify({email:d.email, password:d.password})});
    location.href = HOME[me.role];
  });
}
function initRegister(){
  const form = document.getElementById("registerForm");
  bindForm(form, async d => {
    if (d.password !== d.confirm){ showFieldErrors(form, {confirm:"Passwords do not match."}); throw new Error("Please correct the highlighted fields."); }
    await apiRequest("/auth/register", {method:"POST", body:JSON.stringify({fullName:d.fullName, email:d.email, phone:d.phone, password:d.password})});
    location.href = "/login.html?registered=1";
  });
}
