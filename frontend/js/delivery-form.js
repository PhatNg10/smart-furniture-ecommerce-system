/* Phần nhập nơi giao và ngày lắp: tỉnh, phường, bản đồ, ngày còn trống. Dùng cho trang đặt hàng và trang lập đơn của nhân viên.
   Trang dùng phải có các ô province, wardCode, addressText, installDate trong form và các id map, mapHint, locateBtn */
(function () {
  "use strict";

  function deliveryForm(form, { onChange, onClear }) {
    const byId = id => document.getElementById(id);
    const esc = api.escapeHtml;
    let position = null;      // vị trí được ghim trên bản đồ

    /* ----- Bản đồ ----- */

    let map = null;
    let marker = null;

    function setPosition(point) {
      position = { lat: Number(point.lat.toFixed(6)), lng: Number(point.lng.toFixed(6)) };
      if (marker) marker.setLatLng(point);
      else {
        marker = L.marker(point, { draggable: true }).addTo(map);
        marker.on("dragend", () => setPosition(marker.getLatLng()));
      }
      byId("mapHint").textContent = "Đã ghim vị trí giao hàng. Kéo ghim nếu chưa đúng nhà.";
      byId("mapHint").classList.remove("text-danger");
      onChange();
    }

    function clearPosition() {
      position = null;
      marker?.remove();
      marker = null;
      byId("mapHint").textContent = "Bấm vào bản đồ để ghim đúng nhà nhận hàng.";
      onClear();
    }

    function startMap() {
      if (!window.L) {
        byId("mapHint").textContent = "Không tải được bản đồ, hãy kiểm tra kết nối mạng rồi tải lại trang.";
        return;
      }
      map = L.map("map").setView([10.8506, 106.7719], 11);
      L.tileLayer("https://tile.openstreetmap.org/{z}/{x}/{y}.png", {
        maxZoom: 19, attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>'
      }).addTo(map);
      map.on("click", event => setPosition(event.latlng));
    }

    // Đưa bản đồ tới phường vừa chọn cho dễ tìm nhà. Chỉ gửi tên phường và tỉnh, không gửi số nhà
    async function moveMap(ward, province) {
      if (!map) return;
      for (const [place, zoom] of [[`${ward}, ${province}`, 15], [province, 11]]) {
        try {
          const response = await fetch("https://nominatim.openstreetmap.org/search?format=json&limit=1&countrycodes=vn&q="
            + encodeURIComponent(place));
          const [found] = await response.json();
          if (found) {
            if (!position) map.setView([Number(found.lat), Number(found.lon)], zoom);
            return;
          }
        } catch (e) { return; /* khách vẫn tự kéo bản đồ được */ }
      }
    }

    byId("locateBtn").addEventListener("click", () => {
      if (!map || !navigator.geolocation) { ui.toast("Trình duyệt không cho lấy vị trí, hãy ghim trên bản đồ.", "error"); return; }
      navigator.geolocation.getCurrentPosition(result => {
        const point = L.latLng(result.coords.latitude, result.coords.longitude);
        map.setView(point, 17);
        setPosition(point);
      }, () => ui.toast("Không lấy được vị trí, hãy ghim trên bản đồ.", "error"));
    });

    /* ----- Các ô nhập ----- */

    const province = form.elements.province;
    const ward = form.elements.wardCode;
    const optionRows = (list, label) => `<option value="">${label}</option>`
      + list.map(item => `<option value="${esc(item.code)}">${esc(item.name)}</option>`).join("");

    province.addEventListener("change", async () => {
      clearPosition();
      ward.disabled = true;
      ward.innerHTML = '<option value="">Chọn phường, xã</option>';
      const code = province.value;
      if (!code) return;
      try {
        const list = await api.get(`/api/provinces/${encodeURIComponent(code)}/wards`);
        if (province.value !== code) return;
        ward.innerHTML = optionRows(list, "Chọn phường, xã");
        ward.disabled = false;
      } catch (e) { ui.showError(e); }
    });
    ward.addEventListener("change", () => {
      clearPosition();
      if (ward.value) moveMap(ward.selectedOptions[0].text, province.selectedOptions[0].text);
    });

    /* ----- Ngày lắp và kiểm tra ----- */

    async function loadDates() {
      const dates = await api.get("/api/install-dates");
      form.elements.installDate.innerHTML = '<option value="">Chọn ngày</option>' + dates.map(day =>
        `<option value="${day.workDate}">${esc(ui.dayName(day.workDate))}, ${ui.date(day.workDate)} (còn ${day.freeTeams} đội)</option>`).join("");
    }

    async function start() {
      const [provinces] = await Promise.all([api.get("/api/provinces"), loadDates()]);
      province.innerHTML = optionRows(provinces, "Chọn tỉnh, thành phố");
    }

    function findMissing() {
      const errors = {};
      const need = (name, message) => { if (!form.elements[name].value.trim()) errors[name] = message; };
      need("province", "Hãy chọn tỉnh, thành phố");
      need("wardCode", "Hãy chọn phường, xã");
      need("addressText", "Hãy nhập số nhà, tên đường");
      need("installDate", "Hãy chọn ngày lắp đặt");
      return errors;
    }

    function checkPosition() {
      if (position) return true;
      byId("mapHint").textContent = "Hãy bấm vào bản đồ để ghim nơi giao hàng, phí giao tính theo vị trí này.";
      byId("mapHint").classList.add("text-danger");
      byId("map").scrollIntoView({ block: "center", behavior: "smooth" });
      return false;
    }

    return { start, startMap, loadDates, findMissing, checkPosition, getPosition: () => position };
  }

  window.deliveryForm = deliveryForm;
})();
