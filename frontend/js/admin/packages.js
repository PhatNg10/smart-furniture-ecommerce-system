/* Quản lý gói căn hộ: thông tin gói, các phòng và sản phẩm trong từng phòng */
staff.start(async () => {
  const esc = api.escapeHtml;
  const box = document.getElementById("packageList");
  let shown = [];
  let productNames = {};

  const packages = staff.list(box, {
    load: page => api.get("/api/admin/packages?page=" + page),
    headers: ["", "Tên", "Loại căn hộ", "Giá gói", "Phòng", "Đang bán", ""],
    row: item => [
      `<img src="${esc(item.imageUrl)}" alt="" loading="lazy" />`, `${esc(item.name)}<small>${Number(item.areaM2)} m²</small>`,
      esc(ui.APARTMENT_NAMES[item.apartmentType]), ui.money(item.packagePrice),
      item.rooms.map(room => esc(room.name)).join(", "), item.active ? "Có" : "Ngừng bán",
      `<div class="row-actions">${staff.actionButton("edit", item.id, "Sửa")}${staff.actionButton("active", item.id, item.active ? "Ngừng bán" : "Bán lại")}</div>`
    ],
    after: result => { shown = result.content; }
  });

  /* ----- Các phòng trong form ----- */

  const itemRow = item => `<div class="room-item">
      <select class="form-select" data-item="productId" aria-label="Sản phẩm">${ui.options(productNames, "Chọn sản phẩm", item?.productId)}</select>
      <input type="number" min="1" step="1" class="form-control" data-item="quantity" value="${item?.quantity || 1}" aria-label="Số lượng" />
      <button type="button" class="btn btn-sm btn-outline-danger" data-room-act="removeItem">Bỏ</button></div>`;

  const roomBox = room => `<fieldset class="room-edit">
      <div class="row g-2">
        <div class="col-md-5"><label class="form-label">Tên phòng<input class="form-control" data-room="name" maxlength="50" value="${esc(room?.name)}" /></label></div>
        ${[["lengthCm", "Dài (cm)"], ["widthCm", "Rộng (cm)"], ["heightCm", "Cao (cm)"]].map(([name, label]) =>
          `<div class="col-4 col-md"><label class="form-label">${label}<input type="number" min="1" step="1" class="form-control" data-room="${name}" value="${room?.[name] ?? ""}" /></label></div>`).join("")}
      </div>
      <div class="room-items">${(room?.items || [null]).map(itemRow).join("")}</div>
      <div class="row-actions"><button type="button" class="btn btn-sm btn-outline-custom" data-room-act="addItem">Thêm sản phẩm</button>
        <button type="button" class="btn btn-sm btn-outline-danger" data-room-act="removeRoom">Bỏ phòng này</button></div></fieldset>`;

  function setupRooms(form) {
    const rooms = form.querySelector(".rooms");
    form.querySelector(".add-room").addEventListener("click", () => rooms.insertAdjacentHTML("beforeend", roomBox(null)));
    rooms.addEventListener("click", event => {
      const act = event.target.closest("[data-room-act]")?.dataset.roomAct;
      const room = event.target.closest(".room-edit");
      if (act === "addItem") room.querySelector(".room-items").insertAdjacentHTML("beforeend", itemRow(null));
      if (act === "removeItem") event.target.closest(".room-item").remove();
      if (act === "removeRoom") room.remove();
    });
  }

  function readRooms(form) {
    const number = input => input.value === "" ? null : Number(input.value);
    return [...form.querySelectorAll(".room-edit")].map(room => ({
      name: room.querySelector('[data-room="name"]').value.trim(),
      ...Object.fromEntries(["lengthCm", "widthCm", "heightCm"].map(name => [name, number(room.querySelector(`[data-room="${name}"]`))])),
      items: [...room.querySelectorAll(".room-item")].map(row => ({
        productId: number(row.querySelector('[data-item="productId"]')), quantity: number(row.querySelector('[data-item="quantity"]'))
      }))
    }));
  }

  // Lỗi của phòng có tên dạng rooms[0].items[1].productId, đổi thành câu chỉ rõ phòng nào, ô nào
  const ROOM_FIELDS = { name: "tên phòng", lengthCm: "chiều dài", widthCm: "chiều rộng", heightCm: "chiều cao", items: "sản phẩm", productId: "sản phẩm", quantity: "số lượng" };
  function roomErrors(error) {
    if (!error.fieldErrors) return error;
    const fieldErrors = Object.fromEntries(Object.entries(error.fieldErrors).map(([name, text]) => {
      const room = name.match(/^rooms\[(\d+)\]/);
      if (!room) return [name, text];
      const label = ROOM_FIELDS[name.split(".").pop()] || "thông tin";
      return [name, `Phòng ${Number(room[1]) + 1}, ${label}: ${text.charAt(0).toLowerCase() + text.slice(1)}`];
    }));
    return Object.assign(error, { fieldErrors });
  }

  function openPackage(item) {
    staff.openForm({
      title: item ? "Sửa gói căn hộ" : "Thêm gói căn hộ",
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
        <h3 class="dialog-title">Các phòng</h3><div class="rooms">${(item?.rooms || [null]).map(roomBox).join("")}</div>
        <button type="button" class="btn btn-sm btn-outline-custom add-room">Thêm phòng</button>`,
      ready(form) {
        setupRooms(form);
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
        const data = { ...staff.values(form, "name", "apartmentType", "areaM2", "packagePrice", "description", "imageUrl"), rooms: readRooms(form) };
        try {
          if (item) await api.put("/api/admin/packages/" + item.id, data);
          else await api.post("/api/admin/packages", data);
        } catch (e) { throw roomErrors(e); }
        ui.toast(item ? "Đã lưu gói." : "Đã thêm gói.");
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
  const all = await staff.loadAll("/api/admin/products");
  productNames = Object.fromEntries(all.map(item => [item.id, item.name + (item.active ? "" : " (ngừng bán)")]));
  document.getElementById("addPackage").disabled = false;
});
