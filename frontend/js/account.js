/* Trang hồ sơ: sửa thông tin cá nhân và đổi mật khẩu */
(function () {
  "use strict";

  if (!api.getSession()) { api.goLogin(); return; }

  const profileForm = document.getElementById("profileForm");
  const passwordForm = document.getElementById("passwordForm");

  function showProfile(profile) {
    ["fullName", "phone", "email", "username"].forEach(id => { document.getElementById(id).value = profile[id] || ""; });
    document.getElementById("emailOptIn").checked = profile.emailOptIn;
  }

  function onSubmit(form, action) {
    form.addEventListener("submit", event => {
      event.preventDefault();
      ui.clearFormErrors(form);
      ui.busy(form.querySelector('[type="submit"]'), async () => {
        try {
          await action();
        } catch (e) {
          if (e.status === 401) api.goLogin();
          else ui.showFormErrors(form, e);
        }
      });
    });
  }

  onSubmit(profileForm, async () => {
    showProfile(await api.patch("/api/customer/profile", {
      // Ô để trống thì gửi null, backend giữ giá trị cũ
      fullName: document.getElementById("fullName").value.trim() || null,
      phone: document.getElementById("phone").value.replace(/\s/g, "") || null,
      emailOptIn: document.getElementById("emailOptIn").checked
    }));
    ui.toast("Đã lưu hồ sơ.");
  });

  onSubmit(passwordForm, async () => {
    const { currentPassword, newPassword, confirmPassword } = passwordForm.elements;
    if (newPassword.value !== confirmPassword.value) {
      throw { message: "", fieldErrors: { confirmPassword: "Hai mật khẩu không khớp" } };
    }
    await api.put("/api/auth/password", { currentPassword: currentPassword.value, newPassword: newPassword.value });
    passwordForm.reset();
    ui.toast("Đã đổi mật khẩu. Các thiết bị khác đã bị đăng xuất.");
  });

  api.get("/api/customer/profile").then(showProfile).catch(e => { if (e.status === 401) api.goLogin(); else ui.showError(e); });
})();
