/* Quản lý giảm giá sản phẩm, giảm giá gói, chính sách voucher và mã voucher */
staff.start(() => {
  const esc = api.escapeHtml;
  const tabs = document.getElementById("promoTabs");
  const box = document.getElementById("promoList");
  const addButton = document.getElementById("addPromo");
  const now = () => new Date();

  function saleState(item) {
    if (ui.toDate(item.endAt) <= now()) return "Đã kết thúc";
    return ui.toDate(item.startAt) > now() ? "Sắp chạy" : "Đang chạy";
  }

  const toNames = list => Object.fromEntries(list.map(item => [item.id, item.name]));
  // Giờ Việt Nam lúc này, dạng ô chọn ngày giờ cần
  const localTime = days => new Date(Date.now() + (7 * 60 + days * 1440) * 60000).toISOString().slice(0, 16);
  const timeFields = () => staff.field("startAt", "Bắt đầu", { kind: "datetime-local", value: localTime(0) })
    + staff.field("endAt", "Kết thúc", { kind: "datetime-local", value: localTime(7) });
  const discountField = staff.field("discountPercent", "Giảm (%)", { kind: "number", attrs: 'min="1" max="95" step="1"', col: "col-12" });

  // Giảm giá sản phẩm và giảm giá gói giống nhau, chỉ khác tên trường và đường dẫn
  const saleTab = (label, url, idField, nameField, priceField, source) => ({
    label, add: "Tạo đợt giảm giá",
    load: page => api.get(`${url}?page=${page}`),
    headers: ["Tên", "Giá gốc", "Giảm", "Bắt đầu", "Kết thúc", "Tình trạng", ""],
    row: item => [esc(item[nameField]), ui.money(item[priceField]), item.discountPercent + "%", ui.dateTime(item.startAt), ui.dateTime(item.endAt),
      saleState(item), saleState(item) === "Đã kết thúc" ? "" : staff.actionButton("stop", item.id, "Dừng ngay", "outline-danger")],
    async open(list) {
      const names = toNames((await staff.loadAll(source)).filter(item => item.active));
      staff.openForm({
        title: label, submitLabel: "Tạo",
        body: `<div class="row g-3">${staff.field(idField, "Áp dụng cho", { kind: "select", col: "col-12", options: ui.options(names, "Chọn") })}${discountField}${timeFields()}</div>`,
        async send(form) {
          await api.post(url, staff.values(form, idField, "discountPercent", "startAt", "endAt"));
          ui.toast("Đã tạo đợt giảm giá.");
          await list.show(0);
        }
      });
    },
    stop: (id, list) => staff.confirmAction("Dừng giảm giá", "Giá trở về giá gốc ngay lập tức. Muốn giảm lại thì phải tạo đợt mới.", "Dừng ngay", async () => {
      await api.post(`${url}/${id}/stop`);
      ui.toast("Đã dừng đợt giảm giá.");
      await list.reload();
    })
  });

  const TABS = {
    products: saleTab("Giảm giá sản phẩm", "/api/admin/product-sales", "productId", "productName", "price", "/api/admin/products"),
    packages: saleTab("Giảm giá gói", "/api/admin/package-sales", "packageId", "packageName", "packagePrice", "/api/admin/packages"),
    policies: {
      label: "Chính sách voucher", add: "Tạo chính sách",
      // Danh sách này không chia trang, gói lại cho cùng dạng với các danh sách khác
      load: async () => ({ content: await api.get("/api/admin/voucher-policies"), page: 0, totalPages: 1 }),
      headers: ["Tên", "Giảm", "Đơn tối thiểu", "Giảm tối đa", "Áp dụng cho"],
      row: item => [esc(item.name), item.discountPercent + "%", ui.money(item.minOrderValue),
        item.maxDiscountAmount ? ui.money(item.maxDiscountAmount) : "Không giới hạn", esc(ui.TYPE_NAMES[item.productType] || "Mọi sản phẩm")],
      open: list => staff.openForm({
        title: "Chính sách voucher", submitLabel: "Tạo",
        body: `<div class="row g-3">${staff.field("name", "Tên chính sách", { col: "col-12", attrs: 'maxlength="100"' })}
          ${staff.field("discountPercent", "Giảm (%)", { kind: "number", attrs: 'min="1" max="95" step="1"' })}
          ${staff.field("productType", "Áp dụng cho", { kind: "select", options: ui.options(ui.TYPE_NAMES, "Mọi sản phẩm") })}
          ${staff.field("minOrderValue", "Giá trị đơn tối thiểu (₫)", { kind: "number", value: 0, attrs: 'min="0" step="1000"' })}
          ${staff.field("maxDiscountAmount", "Số tiền giảm tối đa (₫)", { kind: "number", attrs: 'min="0" step="1000"', hint: "Để trống nếu không giới hạn" })}</div>`,
        async send(form) {
          await api.post("/api/admin/voucher-policies", staff.values(form, "name", "discountPercent", "productType", "minOrderValue", "maxDiscountAmount"));
          ui.toast("Đã tạo chính sách.");
          await list.show(0);
        }
      })
    },
    vouchers: {
      label: "Mã voucher", add: "Tạo mã",
      load: page => api.get("/api/admin/vouchers?page=" + page),
      headers: ["Mã", "Chính sách", "Chiến dịch", "Thời hạn", "Đã dùng", "Tình trạng", ""],
      row: item => [`<strong>${esc(item.code)}</strong>`, `${esc(item.policy.name)}<small>Giảm ${item.policy.discountPercent}%</small>`, esc(item.campaignName || "—"),
        `${ui.dateTime(item.startAt)}<small>đến ${ui.dateTime(item.endAt)}</small>`, `${item.usedCount} / ${item.usageLimit}`,
        item.active ? saleState(item) : "Đã tắt", staff.actionButton(item.active ? "turnOff" : "turnOn", item.id, item.active ? "Tắt" : "Bật lại")],
      async open(list) {
        const [policies, campaigns] = await Promise.all([api.get("/api/admin/voucher-policies"), staff.loadAll("/api/admin/campaigns")]);
        if (!policies.length) { ui.toast("Hãy tạo chính sách voucher trước.", "error"); return; }
        staff.openForm({
          title: "Mã voucher", submitLabel: "Tạo",
          body: `<div class="row g-3">${staff.field("code", "Mã", { attrs: 'maxlength="30" style="text-transform: uppercase"' })}
            ${staff.field("usageLimit", "Số lượt dùng", { kind: "number", value: 100, attrs: 'min="1" step="1"' })}
            ${staff.field("policyId", "Chính sách", { kind: "select", options: ui.options(toNames(policies), "Chọn") })}
            ${staff.field("campaignId", "Chiến dịch", { kind: "select", options: ui.options(toNames(campaigns), "Không thuộc chiến dịch nào") })}${timeFields()}</div>`,
          async send(form) {
            const data = staff.values(form, "code", "policyId", "campaignId", "startAt", "endAt", "usageLimit");
            await api.post("/api/admin/vouchers", { ...data, code: data.code?.toUpperCase() });
            ui.toast("Đã tạo mã voucher.");
            await list.show(0);
          }
        });
      },
      async setActive(id, active, list) {
        await api.patch(`/api/admin/vouchers/${id}/active`, { active });
        ui.toast(active ? "Đã bật lại mã." : "Đã tắt mã.");
        await list.reload();
      }
    }
  };

  let tab = "products";
  let list;
  function openTab(name) {
    tab = name;
    tabs.innerHTML = Object.entries(TABS).map(([key, item]) =>
      `<button type="button" data-tab="${key}" aria-pressed="${key === tab}">${item.label}</button>`).join("");
    addButton.textContent = TABS[tab].add;
    // Mỗi mục có khung riêng, để kết quả đến muộn của mục trước không ghi đè lên mục đang xem
    const place = document.createElement("div");
    box.replaceChildren(place);
    list = staff.list(place, TABS[tab]);
    return list.show(0);
  }

  tabs.addEventListener("click", event => {
    const button = event.target.closest("[data-tab]");
    if (button) openTab(button.dataset.tab);
  });
  addButton.addEventListener("click", () => ui.busy(addButton, async () => {
    try { await TABS[tab].open(list); } catch (e) { staff.fail(e); }
  }));
  staff.onAction(box, {
    stop: id => TABS[tab].stop(id, list),
    turnOff: id => TABS.vouchers.setActive(id, false, list),
    turnOn: id => TABS.vouchers.setActive(id, true, list)
  });
  return openTab(tab);
});
