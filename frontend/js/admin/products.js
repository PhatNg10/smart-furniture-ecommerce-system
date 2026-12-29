/* Quản lý sản phẩm và tồn kho */
staff.start(() => {
  const esc = api.escapeHtml;
  const box = document.getElementById("productList");
  const filter = document.getElementById("productFilter");
  const NAMES = ["name", "type", "price", "lengthCm", "widthCm", "heightCm", "material", "color", "description", "modelUrl", "requiresDeposit"];
  let shown = [];
  filter.elements.type.innerHTML = ui.options(ui.TYPE_NAMES, "Tất cả");

  const products = staff.list(box, {
    load: page => api.get("/api/admin/products?" + ui.query({ ...staff.values(filter, "keyword", "type", "active"), page })),
    headers: ["", "Tên", "Loại", "Giá", "Tồn kho", "Đang bán", ""],
    row: item => [
      `<img src="${esc(item.imageUrls[0])}" alt="" loading="lazy" />`,
      `${esc(item.name)}<small>${[item.lengthCm, item.widthCm, item.heightCm].map(Number).join(" × ")} cm${item.modelUrl ? ", có 3D" : ""}</small>`,
      esc(ui.TYPE_NAMES[item.type]), ui.money(item.price),
      item.stockQty > 0 ? item.stockQty : '<strong class="text-danger">Hết hàng</strong>', item.active ? "Có" : "Ngừng bán",
      `<div class="row-actions">${staff.actionButton("edit", item.id, "Sửa")}${staff.actionButton("stock", item.id, "Nhập, xuất kho")}
        ${staff.actionButton("active", item.id, item.active ? "Ngừng bán" : "Bán lại")}</div>`
    ],
    after: result => {
      shown = result.content;
      document.getElementById("productCount").textContent = `${result.totalElements} sản phẩm`;
    }
  });
  const find = id => shown.find(item => item.id === id);

  /* ----- Ảnh và mô hình 3D trong form ----- */

  async function upload(kind, file) {
    const data = new FormData();
    data.append("file", file);
    return (await api.post("/api/admin/files/" + kind, data)).url;
  }

  // Ảnh đứng đầu là ảnh đại diện. Bấm vào ảnh để đưa lên đầu
  function setupFiles(form, images) {
    const list = form.querySelector(".image-list");
    function paint() {
      list.innerHTML = images.map((url, i) => `<li><button type="button" data-first="${i}" title="Đặt làm ảnh đại diện">
          <img src="${esc(url)}" alt="Ảnh ${i + 1}" /></button><button type="button" class="image-remove" data-remove="${i}" aria-label="Bỏ ảnh ${i + 1}">×</button></li>`).join("");
    }
    list.addEventListener("click", event => {
      const first = event.target.closest("[data-first]");
      const remove = event.target.closest("[data-remove]");
      if (remove) images.splice(Number(remove.dataset.remove), 1);
      else if (first) images.unshift(...images.splice(Number(first.dataset.first), 1));
      paint();
    });
    // Chưa tải file xong thì chưa cho lưu
    async function withUpload(input, run) {
      const save = form.querySelector('footer [type="submit"]');
      save.disabled = true;
      try { await run(); } catch (e) { ui.showError(e); } finally { save.disabled = false; input.value = ""; }
    }
    form.elements.imageUrls.addEventListener("change", event => withUpload(event.target, async () => {
      for (const file of event.target.files) { images.push(await upload("images", file)); paint(); }
    }));
    form.elements.modelFile.addEventListener("change", event => withUpload(event.target, async () => {
      if (event.target.files[0]) form.elements.modelUrl.value = await upload("models", event.target.files[0]);
    }));
    paint();
  }

  function openProduct(item) {
    const images = item ? [...item.imageUrls] : [];
    const number = (step, max) => `min="0" step="${step}" ${max ? `max="${max}"` : ""}`;
    staff.openForm({
      title: item ? "Sửa sản phẩm" : "Thêm sản phẩm",
      wide: true,
      body: `<div class="row g-3">
        ${staff.field("name", "Tên sản phẩm", { value: item?.name, attrs: 'maxlength="200"' })}
        ${staff.field("type", "Loại", { kind: "select", col: "col-md-3", options: ui.options(ui.TYPE_NAMES, "Chọn loại", item?.type) })}
        ${staff.field("price", "Giá (₫)", { kind: "number", col: "col-md-3", value: item?.price, attrs: number(1000) })}
        ${staff.field("lengthCm", "Dài (cm)", { kind: "number", col: "col-4", value: item?.lengthCm, attrs: number(.1) })}
        ${staff.field("widthCm", "Rộng (cm)", { kind: "number", col: "col-4", value: item?.widthCm, attrs: number(.1) })}
        ${staff.field("heightCm", "Cao (cm)", { kind: "number", col: "col-4", value: item?.heightCm, attrs: number(.1) })}
        ${staff.field("material", "Chất liệu", { value: item?.material, attrs: 'maxlength="100"' })}
        ${staff.field("color", "Màu sắc", { value: item?.color, attrs: 'maxlength="50"' })}
        ${staff.field("description", "Mô tả", { kind: "textarea", col: "col-12", value: item?.description, attrs: 'maxlength="10000"' })}
        ${item ? "" : staff.field("stockQty", "Số lượng nhập ban đầu", { kind: "number", value: 0, attrs: number(1) })}
        ${staff.field("requiresDeposit", "Phải đặt cọc khi trả lúc nhận hàng", { kind: "checkbox", value: item ? item.requiresDeposit : true })}
        <div class="col-12"><label class="form-label" for="f_images">Ảnh (JPG, PNG, WebP, tối đa 5 MB mỗi ảnh)</label>
          <input id="f_images" name="imageUrls" type="file" class="form-control" accept="image/jpeg,image/png,image/webp" multiple />
          <ul class="image-list"></ul><small>Ảnh đầu tiên là ảnh đại diện, bấm vào một ảnh để đưa lên đầu.</small></div>
        ${staff.field("modelUrl", "Mô hình 3D", { value: item?.modelUrl, attrs: 'maxlength="255" placeholder="Để trống nếu chưa có"' })}
        <div class="col-md-6"><label class="form-label" for="f_model">Tải mô hình lên (GLB, tối đa 20 MB)</label>
          <input id="f_model" name="modelFile" type="file" class="form-control" accept=".glb" /></div></div>`,
      ready: form => setupFiles(form, images),
      async send(form) {
        const data = { ...staff.values(form, ...NAMES), imageUrls: images };
        if (item) await api.put("/api/admin/products/" + item.id, data);
        else await api.post("/api/admin/products", { ...data, ...staff.values(form, "stockQty") });
        ui.toast(item ? "Đã lưu sản phẩm." : "Đã thêm sản phẩm.");
        await products.reload();
      }
    });
  }

  document.getElementById("addProduct").addEventListener("click", () => openProduct(null));
  staff.onAction(box, {
    edit: id => openProduct(find(id)),
    stock(id) {
      const item = find(id);
      staff.openForm({
        title: "Nhập, xuất kho",
        body: `<p>${esc(item.name)}, đang có <strong>${item.stockQty}</strong>.</p><div class="row">
          ${staff.field("change", "Số lượng thay đổi", { kind: "number", col: "col-12", attrs: 'step="1"', hint: "Nhập 10 để thêm 10, nhập -2 để bớt 2" })}</div>`,
        async send(form) {
          await api.post(`/api/admin/products/${id}/stock`, staff.values(form, "change"));
          ui.toast("Đã cập nhật tồn kho.");
          await products.reload();
        }
      });
    },
    async active(id) {
      const { active } = await api.patch(`/api/admin/products/${id}/active`, { active: !find(id).active });
      ui.toast(active ? "Đã bán lại sản phẩm." : "Đã ngừng bán sản phẩm.");
      await products.reload();
    }
  });

  let timer;
  filter.addEventListener("input", () => { clearTimeout(timer); timer = setTimeout(() => products.show(0), 300); });
  filter.addEventListener("submit", event => event.preventDefault());
  return products.show(0);
});
