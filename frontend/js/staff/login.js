/* Trang đăng nhập của nhân viên và quản trị viên */
(function () {
  "use strict";

  const form = document.getElementById("staffLoginForm");
  const message = document.getElementById("loginError");
  const enter = user => location.replace(user.role === "ADMIN" ? "/admin/index.html" : "/staff/orders.html");

  form.addEventListener("submit", event => {
    event.preventDefault();
    message.hidden = true;
    ui.busy(form.querySelector('[type="submit"]'), async () => {
      try {
        enter(await api.post("/api/staff/auth/login", {
          login: form.elements.login.value.trim(), password: form.elements.password.value
        }));
      } catch (e) {
        message.textContent = ui.errorText(e);
        message.hidden = false;
      }
    });
  });

  // Còn phiên đăng nhập thì vào thẳng
  api.get("/api/auth/me").then(user => { if (user.role !== "CUSTOMER") enter(user); }).catch(() => {});
})();
