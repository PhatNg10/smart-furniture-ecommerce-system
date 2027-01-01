/* Quản lý giảm giá sản phẩm, giảm giá gói và voucher. Mục Voucher gồm mã voucher và chính sách */
staff.start(() => {
  const esc = api.escapeHtml;
  const tabs = document.getElementById("promoTabs");
  const subTabs = document.getElementById("voucherTabs");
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

  // Điều kiện của chính sách, ví dụ: Đơn từ 1.000.000 ₫, giảm tối đa 500.000 ₫, chỉ áp dụng cho Đèn
  const policyTerms = policy => [
    Number(policy.minOrderValue) ? "Đơn từ " + ui.money(policy.minOrderValue) : "Mọi giá trị đơn",
    policy.maxDiscountAmount ? "giảm tối đa " + ui.money(policy.maxDiscountAmount) : "không giới hạn số tiền giảm",
    ...(policy.productType ? ["chỉ áp dụng cho " + ui.TYPE_NAMES[policy.productType]] : [])
  ].join(", ");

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
      label: "Chính sách", group: "vouchers", add: "Tạo chính sách",
      // Danh sách này không chia trang, gói lại cho cùng dạng với các danh sách khác
      load: async () => ({ content: await api.get("/api/admin/voucher-policies"), page: 0, totalPages: 1 }),
      headers: ["Tên", "Đơn tối thiểu", "Giảm tối đa", "Áp dụng cho"],
      row: item => [esc(item.name), ui.money(item.minOrderValue),
        item.maxDiscountAmount ? ui.money(item.maxDiscountAmount) : "Không giới hạn", esc(ui.TYPE_NAMES[item.productType] || "Mọi sản phẩm")],
      open: list => staff.openForm({
        title: "Chính sách voucher", submitLabel: "Tạo",
        body: `<div class="row g-3">${staff.field("name", "Tên chính sách", { col: "col-12", attrs: 'maxlength="100"' })}
          ${staff.field("productType", "Áp dụng cho", { kind: "select", col: "col-12", options: ui.options(ui.TYPE_NAMES, "Mọi sản phẩm") })}
          ${staff.field("minOrderValue", "Giá trị đơn tối thiểu (₫)", { kind: "number", value: 0, attrs: 'min="0" step="1000"' })}
          ${staff.field("maxDiscountAmount", "Số tiền giảm tối đa (₫)", { kind: "number", attrs: 'min="0" step="1000"', hint: "Voucher giảm nhiều hơn thì chỉ trừ tới mức này. Để trống nếu không giới hạn" })}</div>`,
        async send(form) {
          await api.post("/api/admin/voucher-policies", staff.values(form, "name", "productType", "minOrderValue", "maxDiscountAmount"));
          ui.toast("Đã tạo chính sách.");
          await list.show(0);
        }
      })
    },
    vouchers: {
      label: "Mã voucher", group: "vouchers", add: "Tạo mã",
      load: page => api.get("/api/admin/vouchers?page=" + page),
      headers: ["Mã", "Giảm", "Chính sách", "Chiến dịch", "Thời hạn", "Đã dùng", "Tình trạng", ""],
      row: item => [`<strong>${esc(item.code)}</strong>`, item.discountPercent + "%", `${esc(item.policy.name)}<small>${esc(policyTerms(item.policy))}</small>`, esc(item.campaignName || "—"),
        `${ui.dateTime(item.startAt)}<small>đến ${ui.dateTime(item.endAt)}</small>`, `${item.usedCount} / ${item.usageLimit}`,
        item.active ? saleState(item) : "Đã tắt", item.active ? staff.actionButton("turnOff", item.id, "Tắt")
          : saleState(item) === "Đã kết thúc" ? "" : staff.actionButton("turnOn", item.id, "Bật lại")],
      async open(list) {
        const [policies, campaigns] = await Promise.all([api.get("/api/admin/voucher-policies"), staff.loadAll("/api/admin/campaigns")]);
        if (!policies.length) { ui.toast("Hãy tạo chính sách trước, ở mục Chính sách bên cạnh.", "error"); return; }
        staff.openForm({
          title: "Mã voucher", submitLabel: "Tạo",
          body: `<div class="row g-3">${staff.field("code", "Mã", { attrs: 'maxlength="30" style="text-transform: uppercase"' })}
            ${staff.field("discountPercent", "Giảm (%)", { kind: "number", attrs: 'min="1" max="95" step="1"' })}
            ${staff.field("policyId", "Chính sách", { kind: "select", col: "col-12", options: ui.options(toNames(policies), "Chọn") })}
            <p class="col-12 mb-0 mt-2 small" id="policyTerms" aria-live="polite">Chính sách quy định đơn tối thiểu và số tiền giảm tối đa.</p>
            ${staff.field("usageLimit", "Số lượt dùng", { kind: "number", value: 100, attrs: 'min="1" step="1"' })}
            ${staff.field("campaignId", "Chiến dịch", { kind: "select", options: ui.options(toNames(campaigns), "Không thuộc chiến dịch nào") })}${timeFields()}</div>`,
          ready(form) {
            form.elements.policyId.addEventListener("change", event => {
              const policy = policies.find(item => item.id === Number(event.target.value));
              form.querySelector("#policyTerms").textContent = policy ? policyTerms(policy) + "." : "";
            });
          },
          async send(form) {
            const data = staff.values(form, "code", "discountPercent", "policyId", "campaignId", "startAt", "endAt", "usageLimit");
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
    const group = TABS[tab].group;
    const button = (key, label, pressed) => `<button type="button" data-tab="${key}" aria-pressed="${pressed}">${label}</button>`;
    tabs.innerHTML = button("products", TABS.products.label, tab === "products") + button("packages", TABS.packages.label, tab === "packages")
      + button("vouchers", "Voucher", group === "vouchers");
    // Hai mục con của Voucher
    subTabs.hidden = !group;
    subTabs.innerHTML = ["vouchers", "policies"].map(key => button(key, TABS[key].label, key === tab)).join("");
    addButton.textContent = TABS[tab].add;
    // Mỗi mục có khung riêng, để kết quả đến muộn của mục trước không ghi đè lên mục đang xem
    const place = document.createElement("div");
    box.replaceChildren(place);
    list = staff.list(place, TABS[tab]);
    return list.show(0);
  }

  [tabs, subTabs].forEach(bar => bar.addEventListener("click", event => {
    const button = event.target.closest("[data-tab]");
    if (button) openTab(button.dataset.tab);
  }));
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
