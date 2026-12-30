/* js/tracking.js — Ghi hành vi và nguồn quảng cáo (mục 3.11 tài liệu)
   Nạp ở mọi trang của khách, SAU api.js */
(function () {
  "use strict";

  // 1. Tạo sessionId ngẫu nhiên, lưu vào sessionStorage (tồn tại suốt tab, không qua tab mới)
  const SESSION_KEY = "furnoraTrackingSession";
  let sessionId = sessionStorage.getItem(SESSION_KEY);
  if (!sessionId) {
    sessionId = "s_" + Date.now().toString(36) + "_" + Math.random().toString(36).slice(2, 9);
    sessionStorage.setItem(SESSION_KEY, sessionId);
  }

  // 2. Đọc utm_source và utm_campaign từ URL, lưu để các trang sau vẫn gửi kèm
  const UTM_SOURCE_KEY   = "furnoraUtmSource";
  const UTM_CAMPAIGN_KEY = "furnoraUtmCampaign";
  const params = new URLSearchParams(location.search);
  if (params.get("utm_source"))   sessionStorage.setItem(UTM_SOURCE_KEY,   params.get("utm_source"));
  if (params.get("utm_campaign")) sessionStorage.setItem(UTM_CAMPAIGN_KEY, params.get("utm_campaign"));

  function getUtm() {
    return {
      utmSource:   sessionStorage.getItem(UTM_SOURCE_KEY)   || undefined,
      utmCampaign: sessionStorage.getItem(UTM_CAMPAIGN_KEY) || undefined,
    };
  }

  // 3. Hàm gửi event — bỏ qua lỗi để không ảnh hưởng UX
  function send(eventName, extra) {
    const payload = Object.assign({
      sessionId,
      eventName,
      pageUrl:  location.href,
      referrer: document.referrer || undefined,
    }, getUtm(), extra);

    // Xóa key có giá trị undefined
    Object.keys(payload).forEach(k => payload[k] === undefined && delete payload[k]);

    // Dùng api.post nếu đã nạp, dùng fetch nếu chưa
    if (window.api && window.api.post) {
      window.api.post("/api/events", payload).catch(() => {});
    } else {
      fetch("/api/events", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(payload),
      }).catch(() => {});
    }
  }

  // 4. PAGE_VIEW mỗi khi mở trang
  document.addEventListener("DOMContentLoaded", () => send("PAGE_VIEW"));

  // 5. PRODUCT_VIEW — trang product-details.html gọi window.tracking.productView(productId)
  // 6. ADD_TO_CART — lắng nghe sự kiện shop:addToCart do products.js dispatch
  // 7. BEGIN_CHECKOUT — trang checkout.html gọi window.tracking.beginCheckout()

  window.tracking = {
    productView:    productId   => send("PRODUCT_VIEW",    { productId }),
    packageView:    packageId   => send("PACKAGE_VIEW",    { packageId }),
    addToCart:      productId   => send("ADD_TO_CART",     { productId }),
    beginCheckout:  ()          => send("BEGIN_CHECKOUT"),
  };

  // Lắng nghe sự kiện thêm vào giỏ từ products.js hoặc trang khác
  document.addEventListener("shop:addToCart", e => {
    if (e.detail && e.detail.productId) window.tracking.addToCart(e.detail.productId);
  });
})();
