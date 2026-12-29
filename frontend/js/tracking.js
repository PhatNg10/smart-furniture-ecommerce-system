/* Ghi hành vi người xem và nguồn quảng cáo để làm báo cáo chiến dịch. Nạp ở mọi trang của khách, sau api.js */
(function () {
  "use strict";

  // Mã của một lượt truy cập, mất khi đóng tab
  let sessionId = sessionStorage.getItem("furnoraTrackingSession");
  if (!sessionId) {
    sessionId = "s_" + Date.now().toString(36) + "_" + Math.random().toString(36).slice(2, 10);
    sessionStorage.setItem("furnoraTrackingSession", sessionId);
  }

  // Vào từ link quảng cáo thì nhớ nguồn, để các trang xem sau đó vẫn tính cho quảng cáo này
  const params = new URLSearchParams(location.search);
  if (params.get("utm_source") || params.get("utm_campaign")) {
    sessionStorage.setItem("furnoraUtm", JSON.stringify({
      utmSource: params.get("utm_source") || undefined,
      utmCampaign: params.get("utm_campaign") || undefined
    }));
  }

  // Lỗi khi ghi hành vi không được làm phiền khách
  function send(eventName, item) {
    const utm = JSON.parse(sessionStorage.getItem("furnoraUtm") || "{}");
    return api.post("/api/events", {
      sessionId, eventName, pageUrl: location.href, referrer: document.referrer || undefined,
      ...utm, productId: item?.productId, packageId: item?.packageId
    }).catch(() => {});
  }

  window.tracking = {
    productView: productId => send("PRODUCT_VIEW", { productId }),
    // Backend không có loại riêng cho gói, ghi là lượt xem trang kèm mã gói
    packageView: packageId => send("PAGE_VIEW", { packageId }),
    addToCart: item => send("ADD_TO_CART", item),
    beginCheckout: () => send("BEGIN_CHECKOUT")
  };

  // Trang chi tiết gói tự ghi sau khi biết mã gói
  if (!location.pathname.startsWith("/packages/")) send("PAGE_VIEW");
})();
