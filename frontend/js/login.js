/* Trang đăng nhập chung của khách, nhân viên và quản trị viên; đăng ký và đặt lại mật khẩu của khách */
(function () {
  "use strict";

  const byId = id => document.getElementById(id);

  // Đăng nhập xong thì quay lại trang đang xem. Chỉ nhận đường dẫn trong trang web này
  function nextPage() {
    const target = new URLSearchParams(location.search).get("redirect") || "";
    try {
      const url = new URL(target, location.origin);
      if (target.startsWith("/") && url.origin === location.origin && url.pathname !== "/login.html") {
        return url.pathname + url.search;
      }
    } catch (e) { /* đường dẫn sai thì về trang chủ */ }
    return "/index.html";
  }

  // Mỗi vai trò vào trang làm việc của mình, khách thì quay lại trang đang xem
  function enter(user) {
    if (user.role === "ADMIN") location.replace("/admin/index.html");
    else if (user.role === "STAFF") location.replace("/staff/orders.html");
    else location.replace(nextPage());
  }

  if (api.getSession()) {
    location.replace(nextPage());
    return;
  }
  // Nhân viên còn phiên đăng nhập thì vào thẳng trang làm việc
  api.get("/api/auth/me").then(user => { if (user.role !== "CUSTOMER") enter(user); }).catch(() => {});

  function showTab(name) {
    ["login", "register", "forgot"].forEach(tab => { byId("tab-" + tab).style.display = tab === name ? "" : "none"; });
    ["login", "register"].forEach(tab => {
      byId(`tab-${tab}-btn`).classList.toggle("active", tab === name);
      byId(`tab-${tab}-btn`).setAttribute("aria-selected", tab === name);
    });
    document.querySelectorAll(".auth-alert").forEach(el => el.classList.remove("show"));
  }
  document.querySelectorAll("[data-tab]").forEach(button =>
    button.addEventListener("click", event => { event.preventDefault(); showTab(button.dataset.tab); }));

  document.querySelectorAll(".toggle-pw").forEach(button => button.addEventListener("click", () => {
    const input = button.parentElement.querySelector("input");
    input.type = input.type === "password" ? "text" : "password";
    button.querySelector("i").classList.toggle("fa-eye");
    button.querySelector("i").classList.toggle("fa-eye-slash");
  }));

  function showAlert(id, message) {
    byId(id).querySelector("span").textContent = message;
    byId(id).classList.add("show");
  }

  // Báo lỗi ngay dưới ô nhập
  function showFieldError(input, message) {
    input.classList.add("is-invalid");
    input.closest(".mb-3").querySelector(".invalid-feedback").textContent = message;
    input.closest(".mb-3").querySelector(".invalid-feedback").style.display = "block";
  }

  function clearErrors(form) {
    form.querySelectorAll(".is-invalid").forEach(el => el.classList.remove("is-invalid"));
    form.querySelectorAll(".invalid-feedback").forEach(el => { el.style.display = ""; });
    document.querySelectorAll(".auth-alert").forEach(el => el.classList.remove("show"));
  }

  // fields: tên trường của backend ứng với ô nhập nào trong form
  async function submit(form, errorAlert, fields, send) {
    clearErrors(form);
    const button = form.querySelector('[type="submit"]');
    button.disabled = true;
    try {
      await send();
    } catch (e) {
      const unknown = Object.keys(e.fieldErrors || {}).filter(name => !fields[name]);
      Object.entries(e.fieldErrors || {}).forEach(([name, message]) => {
        if (fields[name]) showFieldError(byId(fields[name]), message);
      });
      if (unknown.length || !Object.keys(e.fieldErrors || {}).length) showAlert(errorAlert, e.message);
    } finally {
      button.disabled = false;
    }
  }

  byId("loginForm").addEventListener("submit", event => {
    event.preventDefault();
    submit(event.target, "loginError", { login: "loginEmail", password: "loginPassword" }, async () => {
      enter(await api.login(byId("loginEmail").value.trim(), byId("loginPassword").value));
    });
  });

  byId("registerForm").addEventListener("submit", event => {
    event.preventDefault();
    const password = byId("regPassword").value;
    submit(event.target, "registerError", { email: "regEmail", username: "regUsername", password: "regPassword" }, async () => {
      if (password !== byId("regConfirm").value) {
        showFieldError(byId("regConfirm"), "Hai mật khẩu không khớp.");
        return;
      }
      const username = byId("regUsername").value.trim();
      await api.post("/api/auth/register", {
        email: byId("regEmail").value.trim(), username, password, emailOptIn: byId("regPromo").checked
      });
      event.target.reset();
      showTab("login");
      byId("loginEmail").value = username;
      showAlert("loginSuccess", "Đã tạo tài khoản, hãy đăng nhập.");
    });
  });

  // Đặt lại mật khẩu gồm hai bước: nhận mã qua email, rồi nhập mã và mật khẩu mới
  byId("forgotForm").addEventListener("submit", event => {
    event.preventDefault();
    submit(event.target, "forgotError", { email: "forgotEmail" }, async () => {
      await api.post("/api/auth/forgot-password", { email: byId("forgotEmail").value.trim() });
      byId("resetForm").hidden = false;
      showAlert("forgotSuccess", "Nếu email này có tài khoản, mã 6 số đã được gửi tới hộp thư. Mã có hiệu lực trong 10 phút.");
    });
  });

  byId("resetForm").addEventListener("submit", event => {
    event.preventDefault();
    submit(event.target, "forgotError", { code: "resetCode", newPassword: "resetPassword" }, async () => {
      await api.post("/api/auth/reset-password", { code: byId("resetCode").value.trim(), newPassword: byId("resetPassword").value });
      event.target.reset();
      event.target.hidden = true;
      showTab("login");
      showAlert("loginSuccess", "Đã đổi mật khẩu, hãy đăng nhập bằng mật khẩu mới.");
    });
  });
})();
