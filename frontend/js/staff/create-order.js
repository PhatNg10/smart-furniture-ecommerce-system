/* Trang lập đơn tại cửa hàng cho khách. Đơn luôn gắn với một tài khoản khách */
staff.start(async () => {
  const esc = api.escapeHtml;
  const byId = id => document.getElementById(id);
  const form = byId("storeOrderForm");
  let customer = null;
  let items = [];           // { productId hoặc packageId, name, price, stock, quantity }
  let previewNo = 0;

  /* ----- Khách ----- */

  const customerResults = byId("customerResults");
  let customers = [];

  function chooseCustomer(next) {
    customer = next;
    byId("customerChosen").innerHTML = next
      ? `<strong>${esc(next.fullName || next.username)}</strong>, ${esc(next.phone || "chưa có số điện thoại")}, ${esc(next.email)}` : "Chưa chọn khách.";
    byId("contactFields").hidden = !next || !!(next.fullName && next.phone);
    byId("nameField").hidden = !!next?.fullName;
    byId("phoneField").hidden = !!next?.phone;
    customerResults.innerHTML = "";
    preview();
  }

  // Chờ gõ xong rồi mới tìm, kết quả của lần tìm cũ thì bỏ
  function searchBox(input, run) {
    let timer;
    let number = 0;
    const search = async () => {
      const current = ++number;
      try { await run(input.value.trim(), () => current === number); } catch (e) { staff.fail(e); }
    };
    input.addEventListener("input", () => { clearTimeout(timer); timer = setTimeout(search, 300); });
    input.addEventListener("keydown", event => { if (event.key === "Enter") event.preventDefault(); });
    return search;
  }

  searchBox(byId("customerSearch"), async (keyword, isLatest) => {
    if (!keyword) { customerResults.innerHTML = ""; return; }
    const result = await api.get("/api/staff/customers?" + ui.query({ keyword }));
    if (!isLatest()) return;
    customers = result.content;
    customerResults.innerHTML = customers.slice(0, 6).map((item, i) =>
      `<li><button type="button" data-index="${i}" ${item.active ? "" : "disabled"}>${esc(item.fullName || item.username)}
        <small>${esc(item.phone || "")} ${esc(item.email)}${item.active ? "" : ", đã khóa"}</small></button></li>`).join("")
      || "<li>Không tìm thấy khách. Hãy tạo tài khoản mới.</li>";
  });
  customerResults.addEventListener("click", event => {
    const button = event.target.closest("[data-index]");
    if (button) chooseCustomer(customers[button.dataset.index]);
  });

  byId("newCustomer").addEventListener("click", () => staff.openForm({
    title: "Tạo tài khoản khách",
    submitLabel: "Tạo tài khoản",
    body: `<div class="row g-3">${staff.field("fullName", "Họ tên", { attrs: 'maxlength="100"' })}${staff.field("phone", "Số điện thoại", { kind: "tel" })}
      ${staff.field("email", "Email", { kind: "email" })}${staff.field("username", "Tên đăng nhập")}
      ${staff.field("password", "Mật khẩu tạm", { col: "col-12", hint: "Từ 8 ký tự. Đưa cho khách và nhắc khách đổi lại sau khi đăng nhập." })}</div>`,
    async send(dialogForm) {
      chooseCustomer(await api.post("/api/staff/customers", staff.values(dialogForm, "fullName", "phone", "email", "username", "password")));
      ui.toast("Đã tạo tài khoản khách.");
    }
  }));

  /* ----- Món hàng ----- */

  const itemResults = byId("itemResults");
  let found = [];
  const sameItem = (a, b) => a.productId === b.productId && a.packageId === b.packageId;

  const findItems = searchBox(byId("itemSearch"), async (keyword, isLatest) => {
    const isPackage = form.elements.itemKind.value === "package";
    const result = await api.get(isPackage ? "/api/packages" : "/api/products?" + ui.query({ keyword }));
    if (!isLatest()) return;
    // Danh sách gói ngắn và backend không tìm theo tên, nên lọc ngay tại đây
    found = result.content.filter(item => !isPackage || item.name.toLowerCase().includes(keyword.toLowerCase())).slice(0, 8)
      .map(item => ({ ...(isPackage ? { packageId: item.id } : { productId: item.id }), slug: item.slug, name: item.name, price: item.salePrice, imageUrl: item.imageUrl }));
    itemResults.innerHTML = found.map((item, i) => `<li><button type="button" data-index="${i}">
      <img src="${esc(item.imageUrl)}" alt="" />${esc(item.name)} <small>${ui.money(item.price)}</small></button></li>`).join("") || "<li>Không tìm thấy.</li>";
  });
  form.querySelectorAll('[name="itemKind"]').forEach(input => input.addEventListener("change", findItems));

  itemResults.addEventListener("click", async event => {
    const button = event.target.closest("[data-index]");
    if (!button) return;
    const chosen = found[button.dataset.index];
    if (items.some(item => sameItem(item, chosen))) { ui.toast("Món này đã có trong đơn, hãy đổi số lượng ở bảng bên dưới."); return; }
    await ui.busy(button, async () => {
      try {
        const detail = await api.get(`/api/${chosen.packageId ? "packages" : "products"}/${encodeURIComponent(chosen.slug)}`);
        if (!detail.stockQty) { ui.toast("Món này đã hết hàng.", "error"); return; }
        items.push({ ...chosen, stock: detail.stockQty, quantity: 1 });
        paintItems();
      } catch (e) { staff.fail(e); }
    });
  });

  function paintItems() {
    byId("orderItems").innerHTML = staff.table(["", "Tên", "Đơn giá", "Số lượng", ""], items.map((item, i) => [
      `<img src="${esc(item.imageUrl)}" alt="" />`, esc(item.name), ui.money(item.price),
      `<input type="number" class="form-control" min="1" max="${item.stock}" value="${item.quantity}" data-quantity="${i}" aria-label="Số lượng ${esc(item.name)}" />
        <small>Còn ${item.stock}</small>`,
      `<button type="button" class="btn btn-sm btn-outline-danger" data-remove="${i}">Bỏ</button>`]), "Chưa có món nào.");
    preview();
  }
  byId("orderItems").addEventListener("change", event => {
    const item = items[event.target.dataset.quantity];
    if (!item) return;
    item.quantity = Math.min(Math.max(Math.floor(Number(event.target.value)) || 1, 1), item.stock);
    paintItems();
  });
  byId("orderItems").addEventListener("click", event => {
    const button = event.target.closest("[data-remove]");
    if (!button) return;
    items.splice(button.dataset.remove, 1);
    paintItems();
  });

  /* ----- Tiền ----- */

  const itemList = () => items.map(({ productId, packageId, quantity }) => ({ productId, packageId, quantity }));
  const voucherCode = () => form.elements.voucherCode.value.trim().toUpperCase() || null;

  function showTotals(result) {
    const rows = [["Tiền hàng", result?.itemsTotal]];
    if (Number(result?.voucherDiscount) > 0) rows.push(["Voucher", -result.voucherDiscount]);
    rows.push(["Phí giao hàng", result?.shippingFee], ["Tổng cộng", result?.totalAmount]);
    if (result) rows.push(["Trả ngay", form.elements.checkoutMethod.value === "QR" ? result.totalAmount : result.depositAmount]);
    byId("orderTotals").innerHTML = rows.map(([label, value]) =>
      `<div class="summary-line"><span>${label}</span><strong>${value === undefined ? "—" : ui.money(value)}</strong></div>`).join("");
    byId("voucherError").textContent = result?.voucherError || "";
  }

  async function preview() {
    const number = ++previewNo;
    const position = delivery.getPosition();
    if (!customer || !items.length || !position) { showTotals(null); return; }
    try {
      const result = await api.post("/api/staff/orders/preview", {
        customerId: customer.id, items: itemList(),
        order: { ...position, installDate: form.elements.installDate.value || null, voucherCode: voucherCode() }
      });
      if (number === previewNo) showTotals(result);
      return result;
    } catch (e) {
      if (number === previewNo) staff.fail(e);
      return undefined;
    }
  }

  const delivery = deliveryForm(form, { onChange: preview, onClear: () => { previewNo++; showTotals(null); } });
  form.elements.installDate.addEventListener("change", preview);
  form.elements.voucherCode.addEventListener("change", preview);
  form.querySelectorAll('[name="checkoutMethod"]').forEach(input => input.addEventListener("change", preview));

  /* ----- Lập đơn ----- */

  form.addEventListener("submit", event => {
    event.preventDefault();
    ui.busy(byId("createOrder"), async () => {
      ui.clearFormErrors(form);
      if (!customer) { ui.toast("Hãy chọn khách.", "error"); byId("customerSearch").focus(); return; }
      if (!items.length) { ui.toast("Hãy chọn ít nhất một món.", "error"); byId("itemSearch").focus(); return; }
      const missing = delivery.findMissing();
      if (!customer.fullName && !form.elements.customerName.value.trim()) missing.customerName = "Hãy nhập họ tên khách";
      if (!customer.phone && !form.elements.customerPhone.value.trim()) missing.customerPhone = "Hãy nhập số điện thoại khách";
      if (Object.keys(missing).length) { ui.showFormErrors(form, { message: "", fieldErrors: missing }); return; }
      if (!delivery.checkPosition()) return;
      const checked = await preview();
      if (!checked) return;
      if (checked.voucherError) { ui.toast(checked.voucherError, "error"); return; }
      const data = staff.values(form, "receiverName", "receiverPhone", "addressText", "wardCode", "installDate", "note", "customerName", "customerPhone");
      if (customer.fullName) data.customerName = null;
      if (customer.phone) data.customerPhone = null;
      try {
        const created = await api.post("/api/staff/orders", {
          customerId: customer.id, items: itemList(),
          order: { ...data, ...delivery.getPosition(), voucherCode: voucherCode(), checkoutMethod: form.elements.checkoutMethod.value }
        });
        location.href = "order-detail.html?id=" + created.order.id;
      } catch (e) {
        if (e.status === 401) { staff.fail(e); return; }
        // Backend gọi tên ô kèm tên khối, ví dụ order.receiverPhone
        e.fieldErrors = Object.fromEntries(Object.entries(e.fieldErrors).map(([name, text]) => [name.replace(/^order\./, ""), text]));
        ui.showFormErrors(form, e);
      }
    });
  });

  paintItems();
  await delivery.start();
  delivery.startMap();
  await findItems();
});
