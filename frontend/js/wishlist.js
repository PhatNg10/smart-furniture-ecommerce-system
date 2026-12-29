/********** Furnora Wishlist JS **********/
(function () {
  'use strict';

  const WISHLIST_KEY = 'furnoraWishlist';
  const CART_KEY     = 'furnoraCart';

  /* ── helpers ──────────────────────────────────────────────── */
  function getWishlist() {
    try { return JSON.parse(localStorage.getItem(WISHLIST_KEY) || '[]'); }
    catch { return []; }
  }

  function saveWishlist(list) {
    localStorage.setItem(WISHLIST_KEY, JSON.stringify(list));
  }

  function isInWishlist(id) {
    return getWishlist().some(item => item.id === id);
  }

  function addToWishlist(product) {
    const list = getWishlist();
    if (!list.some(item => item.id === product.id)) {
      list.push(product);
      saveWishlist(list);
    }
  }

  function removeFromWishlist(id) {
    saveWishlist(getWishlist().filter(item => item.id !== id));
  }

  function toggleWishlist(product) {
    if (isInWishlist(product.id)) {
      removeFromWishlist(product.id);
      return false; // removed
    } else {
      addToWishlist(product);
      return true;  // added
    }
  }

  /* ── sync heart button icons on page load ─────────────────── */
  function syncHeartButtons() {
    document.querySelectorAll('.heart-btn[data-id]').forEach(btn => {
      const icon = btn.querySelector('i');
      if (!icon) return;
      if (isInWishlist(btn.dataset.id)) {
        icon.classList.replace('fa-regular', 'fa-solid');
        btn.setAttribute('aria-label', 'Xóa khỏi yêu thích');
      } else {
        icon.classList.replace('fa-solid', 'fa-regular');
        btn.setAttribute('aria-label', 'Thêm vào yêu thích');
      }
    });
  }

  /* ── heart button click handler ───────────────────────────── */
  document.addEventListener('click', function (event) {
    const btn = event.target.closest('.heart-btn[data-id]');
    if (!btn) return;

    // main.js already toggles the icon class; we just sync the data
    const product = {
      id      : btn.dataset.id       || '',
      name    : btn.dataset.name     || '',
      price   : btn.dataset.price    || '',
      image   : btn.dataset.image    || '',
      category: btn.dataset.category || ''
    };

    if (!product.id) return;

    const icon = btn.querySelector('i');
    // Determine state AFTER main.js has toggled it (this handler fires after)
    const nowSolid = icon && icon.classList.contains('fa-solid');

    if (nowSolid) {
      addToWishlist(product);
      btn.setAttribute('aria-label', 'Xóa khỏi yêu thích');
    } else {
      removeFromWishlist(product.id);
      btn.setAttribute('aria-label', 'Thêm vào yêu thích');
    }
  });

  /* ── wishlist page renderer ───────────────────────────────── */
  function renderWishlistPage() {
    const grid  = document.getElementById('wishlistGrid');
    const empty = document.getElementById('wishlistEmpty');
    if (!grid) return; // not on wishlist page

    const list = getWishlist();

    if (!list.length) {
      grid.innerHTML  = '';
      grid.classList.add('d-none');
      if (empty) empty.classList.remove('d-none');
      return;
    }

    if (empty) empty.classList.add('d-none');
    grid.classList.remove('d-none');

    grid.innerHTML = list.map(item => {
      const priceNum = parseFloat(String(item.price).replace(/[^0-9.]/g, ''));
      const displayPrice = !isNaN(priceNum)
        ? priceNum.toLocaleString('vi-VN') + '\u00a0₫'
        : item.price;

      return `
      <div class="col-6 col-md-4 col-lg-3 reveal" data-wishlist-col="${item.id}">
        <article class="product-card">
          <a href="product-details.html?id=${escHtml(item.id)}">
            <div class="product-media">
              <img src="${item.image || 'img/product-1.png'}" alt="${escHtml(item.name)}">
            </div>
            <div class="product-info">
              <p>${escHtml(item.category)}</p>
              <h3>${escHtml(item.name)}</h3>
              <div class="price">${escHtml(displayPrice)}</div>
            </div>
          </a>
          <div class="wishlist-card-actions d-flex gap-2 mt-2 px-1">
            <button
              type="button"
              class="btn btn-primary-custom btn-sm flex-grow-1 wishlist-add-to-cart"
              data-id="${escHtml(item.id)}"
              data-name="${escHtml(item.name)}"
              data-price="${escHtml(String(priceNum || item.price))}"
              data-image="${escHtml(item.image || '')}"
              aria-label="Thêm ${escHtml(item.name)} vào giỏ hàng"
            >
              <i class="fa-solid fa-bag-shopping me-1"></i> Thêm vào giỏ
            </button>
            <button
              type="button"
              class="btn btn-outline-custom btn-sm wishlist-remove"
              data-id="${escHtml(item.id)}"
              aria-label="Xóa ${escHtml(item.name)} khỏi yêu thích"
            >
              <i class="fa-solid fa-trash-can"></i>
            </button>
          </div>
        </article>
      </div>`;
    }).join('');

    // Trigger reveal animation for newly inserted elements
    if ('IntersectionObserver' in window) {
      const observer = new IntersectionObserver(entries => {
        entries.forEach(e => {
          if (e.isIntersecting) { e.target.classList.add('visible'); observer.unobserve(e.target); }
        });
      }, { threshold: 0.1 });
      grid.querySelectorAll('.reveal').forEach(el => observer.observe(el));
    } else {
      grid.querySelectorAll('.reveal').forEach(el => el.classList.add('visible'));
    }
  }

  /* ── cart helpers (mirrors main.js) ──────────────────────── */
  function getCart() {
    try { return JSON.parse(localStorage.getItem(CART_KEY) || '[]'); }
    catch { return []; }
  }

  function saveCartLocal(cart) {
    localStorage.setItem(CART_KEY, JSON.stringify(cart));
  }

  function addToCart(item) {
    const cart = getCart();
    const existing = cart.find(p => p.id === item.id);
    if (existing) existing.qty += 1;
    else cart.push({ id: item.id, name: item.name, price: Number(item.price) || 0, image: item.image, qty: 1 });
    saveCartLocal(cart);
    // update cart count badge
    const count = cart.reduce((s, p) => s + p.qty, 0);
    document.querySelectorAll('.cart-count-js').forEach(el => el.textContent = count);
  }

  /* ── wishlist page event delegation ──────────────────────── */
  document.addEventListener('click', function (event) {
    // Add to cart
    const addBtn = event.target.closest('.wishlist-add-to-cart');
    if (addBtn) {
      addToCart({
        id   : addBtn.dataset.id,
        name : addBtn.dataset.name,
        price: addBtn.dataset.price,
        image: addBtn.dataset.image
      });
      const original = addBtn.innerHTML;
      addBtn.innerHTML = '<i class="fa-solid fa-check me-1"></i> Đã thêm!';
      addBtn.disabled = true;
      setTimeout(() => { addBtn.innerHTML = original; addBtn.disabled = false; }, 1400);
      return;
    }

    // Remove from wishlist
    const removeBtn = event.target.closest('.wishlist-remove');
    if (removeBtn) {
      removeFromWishlist(removeBtn.dataset.id);
      renderWishlistPage();
      return;
    }
  });

  /* ── escape helper ────────────────────────────────────────── */
  function escHtml(str) {
    return String(str)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  /* ── init ─────────────────────────────────────────────────── */
  document.addEventListener('DOMContentLoaded', function () {
    syncHeartButtons();
    renderWishlistPage();
  });
  // Trang cửa hàng và chi tiết sản phẩm vẽ thẻ sau khi gọi backend
  document.addEventListener('shop:rendered', syncHeartButtons);

})();
