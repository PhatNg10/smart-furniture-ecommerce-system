/* Quản lý thông tin bán của gói căn hộ. Phòng và đồ trong phòng sửa ở package-rooms.html */
staff.start(async () => {
  const esc = api.escapeHtml;
  const box = document.getElementById("packageList");
  let shown = [];
  const FIELDS = ["name", "apartmentType", "areaM2", "packagePrice", "description", "imageUrl"];

  const packages = staff.list(box, {
    load: page => api.get("/api/admin/packages?page=" + page),
    headers: ["", "Tên", "Loại căn hộ", "Giá gói", "Phòng", "Đang bán", ""],
    row: item => [
      `<img src="${esc(item.imageUrl)}" alt="" loading="lazy" />`, `${esc(item.name)}<small>${Number(item.areaM2)} m²</small>`,
      esc(ui.APARTMENT_NAMES[item.apartmentType]), ui.money(item.packagePrice),
      item.rooms.map(room => esc(room.name)).join(", ") || "Chưa có phòng", item.active ? "Có" : "Ngừng bán",
      `<div class="row-actions">${staff.actionButton("edit", item.id, "Sửa")}${staff.actionButton("active", item.id, item.active ? "Ngừng bán" : "Bán lại")}</div>`
    ],
    after: result => { shown = result.content; }
  });

  /* ----- Ô tổng giá đồ trong phòng ----- */

  const totalOf = items => items.reduce((sum, item) => sum + Number(item.price) * item.quantity, 0);
  const countOf = items => items.reduce((sum, item) => sum + item.quantity, 0);

  function roomTotals(item) {
    const items = item.rooms.flatMap(room => room.items);
    return `<section class="room-totals" data-total="${totalOf(items)}">
      <div class="room-totals-head"><h3>Tổng giá đồ trong phòng</h3>
        <a class="btn btn-sm btn-outline-custom" href="package-rooms.html?id=${item.id}">Sắp phòng, đổi đồ</a></div>
      <table><tbody>${item.rooms.map(room =>
        `<tr><td>${esc(room.name)}</td><td>${countOf(room.items)} món</td><td>${ui.money(totalOf(room.items))}</td></tr>`).join("")
        || '<tr><td colspan="3">Gói chưa có phòng nào.</td></tr>'}</tbody>
        <tfoot><tr><th>Tổng cộng</th><th>${countOf(items)} món</th><th>${ui.money(totalOf(items))}</th></tr></tfoot></table>
      <p class="price-gap" aria-live="polite"></p>
      <small>Tính theo giá bán lẻ hiện tại, chưa trừ khuyến mãi.</small></section>`;
  }

  // So giá gói đang nhập với tổng giá mua lẻ
  function showGap(form) {
    const total = Number(form.querySelector(".room-totals").dataset.total);
    const price = form.elements.packagePrice.value;
    const gap = total - Number(price);
    const percent = Math.abs(gap / total * 100).toLocaleString("vi-VN", { maximumFractionDigits: 1 });
    form.querySelector(".price-gap").textContent = !total || price === "" ? ""
      : gap === 0 ? "Giá gói bằng tổng giá mua lẻ."
        : `Giá gói ${gap > 0 ? "thấp hơn" : "cao hơn"} mua lẻ ${ui.money(Math.abs(gap))} (${percent}%).`;
  }

  function openPackage(item) {
    staff.openForm({
      title: item ? "Sửa thông tin bán của gói" : "Thêm gói căn hộ",
      wide: true,
      body: `<div class="row g-3">
        ${staff.field("name", "Tên gói", { value: item?.name, attrs: 'maxlength="200"' })}
        ${staff.field("apartmentType", "Loại căn hộ", { kind: "select", options: ui.options(ui.APARTMENT_NAMES, "Chọn loại", item?.apartmentType) })}
        ${staff.field("areaM2", "Diện tích (m²)", { kind: "number", value: item?.areaM2, attrs: 'min="1" step="0.1"' })}
        ${staff.field("packagePrice", "Giá trọn gói (₫)", { kind: "number", value: item?.packagePrice, attrs: 'min="0" step="1000"' })}
        ${staff.field("description", "Mô tả", { kind: "textarea", col: "col-12", value: item?.description, attrs: 'maxlength="10000"' })}
        ${staff.field("imageUrl", "Đường dẫn ảnh", { value: item?.imageUrl, attrs: 'maxlength="255"' })}
        <div class="col-md-6"><label class="form-label" for="f_file">Tải ảnh lên (tối đa 5 MB)</label>
          <input id="f_file" name="imageFile" type="file" class="form-control" accept="image/jpeg,image/png,image/webp" /></div></div>
        ${item ? roomTotals(item) : '<p class="mt-3 mb-0">Lưu xong sẽ mở trang sắp phòng để thêm phòng và đồ. Gói chỉ bán được khi đã có phòng.</p>'}`,
      ready(form) {
        if (item) {
          const before = JSON.stringify(staff.values(form, ...FIELDS));
          showGap(form);
          form.elements.packagePrice.addEventListener("input", () => showGap(form));
          form.querySelector(".room-totals a").addEventListener("click", event => {
            const same = JSON.stringify(staff.values(form, ...FIELDS)) === before;
            if (!same && !confirm("Thông tin vừa sửa chưa lưu và sẽ mất. Vẫn chuyển sang trang sắp phòng?")) event.preventDefault();
          });
        }
        form.elements.imageFile.addEventListener("change", async event => {
          const file = event.target.files[0];
          if (!file) return;
          const save = form.querySelector('footer [type="submit"]');
          save.disabled = true;
          try {
            const data = new FormData();
            data.append("file", file);
            form.elements.imageUrl.value = (await api.post("/api/admin/files/images", data)).url;
          } catch (e) { ui.showError(e); } finally { save.disabled = false; event.target.value = ""; }
        });
      },
      async send(form) {
        const data = staff.values(form, ...FIELDS);
        if (!item) {
          const created = await api.post("/api/admin/packages", data);
          location.href = "package-rooms.html?id=" + created.id;
          return;
        }
        await api.put("/api/admin/packages/" + item.id, data);
        ui.toast("Đã lưu thông tin bán.");
        await packages.reload();
      }
    });
  }

  document.getElementById("addPackage").addEventListener("click", () => openPackage(null));
  staff.onAction(box, {
    edit: id => openPackage(shown.find(item => item.id === id)),
    async active(id) {
      const { active } = await api.patch(`/api/admin/packages/${id}/active`, { active: !shown.find(item => item.id === id).active });
      ui.toast(active ? "Đã bán lại gói." : "Đã ngừng bán gói.");
      await packages.reload();
    }
  });

  await packages.show(0);
  document.getElementById("addPackage").disabled = false;
});
