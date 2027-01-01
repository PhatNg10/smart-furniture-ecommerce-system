/* Phần nhập nơi giao và ngày lắp: tỉnh, phường, bản đồ, ngày còn trống. Dùng cho trang đặt hàng và trang lập đơn của nhân viên.
   Trang dùng phải nạp date-picker.js trước, có các ô province, wardCode, addressText, installDate trong form và các id map, mapHint, locateBtn */
(function () {
  "use strict";

  const STORE = [10.8506, 106.7719];     // 1 Võ Văn Ngân, giống STORE_LAT, STORE_LNG của backend

  function deliveryForm(form, { onChange, onClear }) {
    const byId = id => document.getElementById(id);
    const esc = api.escapeHtml;
    let position = null;      // vị trí được ghim trên bản đồ
    let pinnedByHand = false; // khách tự chấm hoặc kéo ghim
    let searchNo = 0;         // chỉ dùng kết quả của lần tìm mới nhất

    /* ----- Bản đồ ----- */

    let map = null;
    let marker = null;

    function showHint(text) {
      byId("mapHint").textContent = text;
      byId("mapHint").classList.remove("text-danger");
    }

    function setPosition(point, hint = "Đã ghim vị trí giao hàng. Kéo ghim nếu chưa đúng nhà.", byHand = true) {
      if (byHand) searchNo++;
      pinnedByHand = byHand;
      position = { lat: Number(point.lat.toFixed(6)), lng: Number(point.lng.toFixed(6)) };
      if (marker) marker.setLatLng(point);
      else {
        marker = L.marker(point, { draggable: true }).addTo(map);
        marker.on("dragend", () => setPosition(marker.getLatLng()));
      }
      showHint(hint);
      onChange();
    }

    function clearPosition() {
      searchNo++;
      position = null;
      marker?.remove();
      marker = null;
      picker.setEarliest(null);
      showHint("Nhập xong địa chỉ thì bản đồ tự ghim, hoặc bấm vào bản đồ để ghim đúng nhà.");
      onClear();
    }

    function startMap() {
      if (!window.L) {
        byId("mapHint").textContent = "Không tải được bản đồ, hãy kiểm tra kết nối mạng rồi tải lại trang.";
        return;
      }
      map = L.map("map").setView(STORE, 11);
      L.tileLayer("https://tile.openstreetmap.org/{z}/{x}/{y}.png", {
        maxZoom: 19, attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>'
      }).addTo(map);
      L.circleMarker(STORE, { radius: 8, color: "#fff", weight: 2, fillColor: "#b86b4b", fillOpacity: 1, interactive: false })
        .bindTooltip("Cửa hàng", { permanent: true, direction: "top", offset: [0, -6] }).addTo(map);
      map.on("click", event => setPosition(event.latlng));
    }

    /* ----- Tìm địa chỉ trên bản đồ bằng Nominatim, mỗi giây gửi tối đa một lượt ----- */

    const found = new Map();
    let lastCall = Promise.resolve();

    function search(params) {
      const query = new URLSearchParams({ format: "json", countrycodes: "vn", ...params }).toString();
      if (!found.has(query)) {
        const request = lastCall.then(async () => {
          const response = await fetch("https://nominatim.openstreetmap.org/search?" + query);
          if (!response.ok) throw new Error("Không tìm được địa chỉ");
          return response.json();
        });
        lastCall = request.catch(() => found.delete(query)).then(() => new Promise(done => setTimeout(done, 1100)));
        found.set(query, request);
      }
      return found.get(query);
    }

    const pointOf = place => L.latLng(Number(place.lat), Number(place.lon));
    const isHouse = place => place.type === "house" || place.class === "building";
    // Bỏ kết quả là cả phường, cả khu, chỉ lấy nhà, đường hoặc địa điểm
    const isExact = place => isHouse(place) || !["boundary", "place"].includes(place.class);

    // Tìm số nhà trước, không có thì tìm tên đường, chỉ trong phạm vi phường đã chọn
    async function findAddress(address, wardPlace) {
      const [south, north, west, east] = wardPlace.boundingbox;
      const inWard = { viewbox: [west, north, east, south].join(","), bounded: 1, limit: 5 };
      const street = address.replace(/^((số|nhà|hẻm|ngõ|ngách|kiệt)\s+)*[a-z]{0,2}\d+[\wđ/.-]*[\s,]+/i, "").replace(/^đường\s+(?=\D)/i, "").trim();
      for (const q of new Set([address, street])) {
        if (!q) continue;
        const places = (await search({ q, ...inWard })).filter(isExact);
        const best = places.find(isHouse) || places.find(place => place.class === "highway") || places[0];
        if (best) return best;
      }
      return null;
    }

    // Nhập xong địa chỉ thì bản đồ ghim theo. Sau đó khách chấm lại ghim thì địa chỉ đã nhập vẫn giữ nguyên
    async function followAddress() {
      if (!map || !ward.value) return;
      const number = ++searchNo;
      const address = form.elements.addressText.value.trim();
      const provinceName = province.selectedOptions[0].text;
      const wardName = `${ward.selectedOptions[0].text}, ${provinceName}`;
      // Ghim cũ do bản đồ tự đặt không còn đúng với địa chỉ mới
      const dropOldPin = () => { if (position && !pinnedByHand) { clearPosition(); searchNo = number; } };
      if (address) showHint("Đang tìm địa chỉ trên bản đồ...");
      try {
        const [wardPlace] = await search({ q: wardName, limit: 1 });
        if (number !== searchNo) return;
        if (wardPlace && !position) map.setView(pointOf(wardPlace), 15);
        const place = address && wardPlace ? await findAddress(address, wardPlace) : null;
        if (number !== searchNo) return;
        if (place) {
          map.setView(pointOf(place), 17);
          setPosition(pointOf(place), isHouse(place) ? "Đã ghim theo địa chỉ. Kéo ghim nếu chưa đúng nhà."
            : "Bản đồ chưa có số nhà này nên ghim ở tên đường. Hãy kéo ghim tới đúng nhà.", false);
          return;
        }
        if (!wardPlace && !position) {
          const [provincePlace] = await search({ q: provinceName, limit: 1 });
          if (number !== searchNo) return;
          if (provincePlace) map.setView(pointOf(provincePlace), 11);
        }
      } catch (e) {
        if (number !== searchNo) return;
      }
      dropOldPin();
      if (address) {
        showHint(position ? "Không tìm thấy địa chỉ này trên bản đồ, ghim đang ở chỗ đã chấm. Kéo ghim nếu chưa đúng nhà."
          : "Không tìm thấy địa chỉ này trên bản đồ. Hãy bấm vào bản đồ để ghim đúng nhà.");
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
      followAddress();
    });
    form.elements.addressText.addEventListener("change", followAddress);

    /* ----- Ngày lắp và kiểm tra ----- */

    const picker = datePicker(form.elements.installDate, onChange);

    // Nhận quãng đường backend vừa tính để khóa những ngày giao không kịp
    function showRoute(preview) {
      if (!preview.earliestInstallDate) return;
      const km = Number(preview.distanceKm).toLocaleString("vi-VN", { maximumFractionDigits: 1 });
      picker.setEarliest(preview.earliestInstallDate, km + " km");
    }

    async function loadDates() {
      const dates = await api.get("/api/install-dates");
      picker.setDates(dates.map(day => day.workDate));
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
      const dateError = picker.problem();
      if (dateError) errors.installDate = dateError;
      return errors;
    }

    function checkPosition() {
      if (position) return true;
      byId("mapHint").textContent = "Hãy bấm vào bản đồ để ghim nơi giao hàng, phí giao tính theo vị trí này.";
      byId("mapHint").classList.add("text-danger");
      byId("map").scrollIntoView({ block: "center", behavior: "smooth" });
      return false;
    }

    return { start, startMap, loadDates, showRoute, findMissing, checkPosition, getPosition: () => position, getInstallDate: picker.getValue };
  }

  window.deliveryForm = deliveryForm;
})();
