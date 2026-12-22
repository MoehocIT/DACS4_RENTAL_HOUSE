let map;
let marker;
let leafletPromise;

function loadLeaflet() {
  if (window.L) return Promise.resolve(window.L);
  if (!leafletPromise) {
    leafletPromise = new Promise((resolve, reject) => {
      const css = document.createElement("link");
      css.rel = "stylesheet";
      css.href = "https://unpkg.com/leaflet@1.9.4/dist/leaflet.css";
      css.integrity = "sha256-p4NxAoJBhIIN+hmNHrzRCf9tD/miZyoHS5obTRR9BMY=";
      css.crossOrigin = "anonymous";
      document.head.append(css);
      const script = document.createElement("script");
      script.src = "https://unpkg.com/leaflet@1.9.4/dist/leaflet.js";
      script.integrity = "sha256-20nQCchB9co0qIjJZRGuk2/Z9VM+kNiyxNV1lvTlZBo=";
      script.crossOrigin = "anonymous";
      script.onload = () => resolve(window.L);
      script.onerror = () => reject(new Error("Không tải được bản đồ."));
      document.head.append(script);
    }).catch((error) => { leafletPromise = null; throw error; });
  }
  return leafletPromise;
}

export async function showLocationMap(container, latitude, longitude, onSelect) {
  const L = await loadLeaflet();
  const hasPosition = latitude !== "" && longitude !== "" &&
    Number.isFinite(Number(latitude)) && Number.isFinite(Number(longitude)) &&
    Math.abs(Number(latitude)) <= 90 && Math.abs(Number(longitude)) <= 180;
  const center = hasPosition ? [Number(latitude), Number(longitude)] : [10.7769, 106.7009];
  if (!map) {
    map = L.map(container).setView(center, 13);
    L.tileLayer("https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png", {
      maxZoom: 19, attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>'
    }).addTo(map);
    map.on("click", (event) => {
      marker = marker || L.circleMarker(event.latlng, { radius: 9, color: "#315d46" }).addTo(map);
      marker.setLatLng(event.latlng);
      onSelect(event.latlng.lat, event.latlng.lng);
    });
  } else map.setView(center, 13);
  if (marker) { marker.remove(); marker = null; }
  if (hasPosition) marker = L.circleMarker(center, { radius: 9, color: "#315d46" }).addTo(map);
  requestAnimationFrame(() => map.invalidateSize());
}

export function compressRoomPhoto(file) {
  return new Promise((resolve, reject) => {
    if (!file || !file.type.startsWith("image/")) return reject(new Error("Hãy chọn một tệp ảnh."));
    const url = URL.createObjectURL(file);
    const image = new Image();
    image.onerror = () => { URL.revokeObjectURL(url); reject(new Error("Không đọc được ảnh.")); };
    image.onload = () => {
      try {
        const canvas = document.createElement("canvas");
        const scale = Math.min(1, 1200 / Math.max(image.width, image.height));
        canvas.width = Math.max(1, Math.round(image.width * scale));
        canvas.height = Math.max(1, Math.round(image.height * scale));
        const context = canvas.getContext("2d");
        context.fillStyle = "#fff";
        context.fillRect(0, 0, canvas.width, canvas.height);
        context.drawImage(image, 0, 0, canvas.width, canvas.height);
        let data = "";
        for (const quality of [0.8, 0.65, 0.5, 0.35]) {
          data = canvas.toDataURL("image/jpeg", quality);
          if (data.length <= 200000) break;
        }
        if (data.length > 200000) {
          const small = document.createElement("canvas");
          small.width = Math.max(1, Math.round(canvas.width * 0.5));
          small.height = Math.max(1, Math.round(canvas.height * 0.5));
          small.getContext("2d").drawImage(canvas, 0, 0, small.width, small.height);
          data = small.toDataURL("image/jpeg", 0.4);
        }
        if (data.length > 200000) throw new Error("Ảnh quá lớn sau khi nén.");
        resolve(data);
      } catch (error) { reject(error); }
      finally { URL.revokeObjectURL(url); }
    };
    image.src = url;
  });
}
