/********** Template JS **********/
document.addEventListener("DOMContentLoaded", () => {
  const preloader = document.getElementById("preloader");
  window.addEventListener("load", () => setTimeout(() => preloader?.classList.add("loaded"), 250));

  // Mobile menu
  document.querySelectorAll('.navbar .nav-link[href*="#"]').forEach(link => {
    link.addEventListener("click", () => {
      const nav = document.getElementById("mainNav");
      if (nav?.classList.contains("show")) bootstrap.Collapse.getOrCreateInstance(nav).hide();
    });
  });

  // Back-to-top
  const backTop = document.getElementById("backToTop");
  const toggleBackTop = () => backTop?.classList.toggle("show", window.scrollY > 500);
  window.addEventListener("scroll", toggleBackTop, { passive: true });
  toggleBackTop();
  backTop?.addEventListener("click", () => window.scrollTo({ top: 0, behavior: "smooth" }));

  // Reveal sections
  const reveals = document.querySelectorAll(".reveal");
  if ("IntersectionObserver" in window) {
    const observer = new IntersectionObserver(entries => {
      entries.forEach(entry => {
        if (entry.isIntersecting) {
          entry.target.classList.add("visible");
          observer.unobserve(entry.target);
        }
      });
    }, { threshold: .12 });
    reveals.forEach(el => observer.observe(el));
  } else {
    reveals.forEach(el => el.classList.add("visible"));
  }

  // Animated statistics counter
  const counters = document.querySelectorAll(".counter");
  const animateCounter = el => {
    const target = Number(el.dataset.target || 0);
    const duration = 1200;
    const start = performance.now();
    const step = now => {
      const progress = Math.min((now - start) / duration, 1);
      const eased = 1 - Math.pow(1 - progress, 3);
      el.textContent = Math.floor(target * eased).toLocaleString();
      if (progress < 1) requestAnimationFrame(step);
    };
    requestAnimationFrame(step);
  };
  if ("IntersectionObserver" in window && counters.length) {
    const counterObserver = new IntersectionObserver(entries => {
      entries.forEach(entry => {
        if (entry.isIntersecting && !entry.target.dataset.done) {
          entry.target.dataset.done = "true";
          animateCounter(entry.target);
        }
      });
    }, { threshold: .6 });
    counters.forEach(el => counterObserver.observe(el));
  }

  // Custom cursor
  if (window.matchMedia("(pointer:fine)").matches) {
    document.body.classList.add("cursor-ready");
    const dot = document.querySelector(".cursor-dot");
    const ring = document.querySelector(".cursor-ring");
    let mouseX = 0, mouseY = 0, ringX = 0, ringY = 0;

    window.addEventListener("mousemove", e => {
      mouseX = e.clientX; mouseY = e.clientY;
      if (dot) { dot.style.left = `${mouseX}px`; dot.style.top = `${mouseY}px`; }
    }, { passive: true });

    const renderCursor = () => {
      ringX += (mouseX - ringX) * .18;
      ringY += (mouseY - ringY) * .18;
      if (ring) { ring.style.left = `${ringX}px`; ring.style.top = `${ringY}px`; }
      requestAnimationFrame(renderCursor);
    };
    renderCursor();

    document.querySelectorAll("a, button, input, select, textarea").forEach(el => {
      el.addEventListener("mouseenter", () => document.body.classList.add("cursor-hover"));
      el.addEventListener("mouseleave", () => document.body.classList.remove("cursor-hover"));
    });
  }
});

/* Giỏ hàng: số trên biểu tượng giỏ và thêm món. Trang giỏ hàng nằm ở cart.js */
(function () {
  "use strict";

  function showCount(cart) {
    const count = cart.items.reduce((sum, item) => sum + item.quantity, 0);
    document.querySelectorAll(".cart-count-js").forEach(el => { el.textContent = count; });
  }

  // item gồm productId hoặc packageId, và quantity. Trả về đúng nếu đã thêm
  async function add(item, button) {
    if (!api.getSession()) { api.goLogin(); return false; }
    return ui.busy(button, async () => {
      try {
        showCount(await api.post("/api/customer/cart/items", item));
        window.tracking?.addToCart(item);
        ui.toast("Đã thêm vào giỏ hàng.");
        return true;
      } catch (e) {
        if (e.status === 401) api.goLogin();
        else ui.showError(e);
        return false;
      }
    });
  }

  window.cart = { add, showCount };

  if (api.getSession()) api.get("/api/customer/cart").then(showCount).catch(() => { /* trang vẫn dùng được khi không đếm được giỏ */ });
})();

/* Ô tìm kiếm mở từ biểu tượng kính lúp trên menu */
document.querySelectorAll(".search-btn").forEach(button => button.addEventListener("click", () => {
  let overlay = document.getElementById("searchOverlay");
  if (!overlay) {
    overlay = document.createElement("div");
    overlay.id = "searchOverlay";
    overlay.setAttribute("role", "dialog");
    overlay.setAttribute("aria-label", "Tìm kiếm sản phẩm");
    overlay.innerHTML = `<form class="search-box" action="shop.html">
      <i class="fa-solid fa-magnifying-glass"></i>
      <input name="keyword" type="search" placeholder="Tìm kiếm sản phẩm" aria-label="Từ khóa tìm kiếm" autocomplete="off" required />
      <button type="button" class="close-search" aria-label="Đóng tìm kiếm"><i class="fa-solid fa-xmark"></i></button>
    </form>`;
    document.body.append(overlay);
    const close = () => overlay.classList.remove("active");
    overlay.addEventListener("click", event => {
      if (event.target === overlay || event.target.closest(".close-search")) close();
    });
    document.addEventListener("keydown", event => { if (event.key === "Escape") close(); });
  }
  overlay.classList.add("active");
  overlay.querySelector("input").focus();
}));

/* Menu tài khoản ở trang hồ sơ, yêu thích và đơn hàng */
(function () {
  "use strict";
  const nav = document.getElementById("accountNav");
  const session = api.getSession();
  if (!nav || !session) return;
  const links = [
    ["account.html", "fa-regular fa-user", "Hồ sơ"],
    ["orders.html", "fa-solid fa-box", "Đơn hàng"],
    ["wishlist.html", "fa-regular fa-heart", "Yêu thích"]
  ];
  nav.innerHTML = `<nav class="account-nav" aria-label="Menu tài khoản">
    <div class="account-nav-header"><span>${api.escapeHtml(session.name.charAt(0).toUpperCase())}</span><strong>${api.escapeHtml(session.name)}</strong></div>
    <ul>${links.map(([href, icon, name]) => `<li><a href="${href}" ${location.pathname.endsWith(href) ? 'class="active" aria-current="page"' : ""}>
      <i class="${icon}"></i>${name}</a></li>`).join("")}
      <li><button type="button" id="logoutBtn"><i class="fa-solid fa-right-from-bracket"></i>Đăng xuất</button></li></ul></nav>`;
  document.getElementById("logoutBtn").addEventListener("click", api.logout);
})();
