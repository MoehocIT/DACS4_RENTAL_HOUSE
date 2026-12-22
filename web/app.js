import { showLocationMap, compressRoomPhoto } from "./room-tools.js";
import { firebaseConfig, isFirebaseConfigured } from "./firebase-config.js";
let createUserWithEmailAndPassword, signInWithEmailAndPassword, signOut;
let collection, getDocs, query, where, addDoc, setDoc, doc, serverTimestamp, updateDoc, deleteDoc, deleteField;
let onSnapshot, writeBatch;

const $ = (selector) => document.querySelector(selector);
const roomGrid = $("#roomGrid");
const resultsLabel = $("#resultsLabel");
const emptyState = $("#emptyState");
const loadError = $("#loadError");
const authDialog = $("#authDialog");
const postDialog = $("#postDialog");
const detailDialog = $("#detailDialog");
const authForm = $("#authForm");
const postForm = $("#postForm");
const currency = new Intl.NumberFormat("vi-VN");
const demoRooms = [
  { id: "demo-1", title: "Phòng sáng thoáng, có ban công nhỏ", address: "Phường 4, Quận 3, TP. Hồ Chí Minh", monthlyPrice: 3800000, phone: "0900000001", latitude: 10.782, longitude: 106.686, active: true, demo: true },
  { id: "demo-2", title: "Studio riêng tư, đầy đủ nội thất", address: "Phường 13, Bình Thạnh, TP. Hồ Chí Minh", monthlyPrice: 5200000, phone: "0900000002", latitude: 10.806, longitude: 106.711, active: true, demo: true },
  { id: "demo-3", title: "Phòng gần trường, giờ giấc tự do", address: "Phường Linh Trung, TP. Thủ Đức", monthlyPrice: 2700000, phone: "0900000003", latitude: 10.870, longitude: 106.772, active: true, demo: true }
];

let db = null;
let auth = null;
let currentUser = null;
let rooms = [];
let userLocation = null;
let authMode = "login";
let toastTimer;
let editingRoom = null;
let photoData = null;
let photoTask = null;
let photoRevision = 0;
let savedOnly = false;
let unsubscribeFavorites = null;
const demoPhotos = ["./assets/rental_banner_living.jpg", "./assets/rental_banner_bedroom.jpg", "./assets/rental_banner_apartment.jpg"];

function roomPhotoSource(room, index = 0) {
  if (typeof room.imageData === "string" && room.imageData.startsWith("data:image/jpeg;base64,") && room.imageData.length <= 200000) return room.imageData;
  return room.demo ? demoPhotos[index % demoPhotos.length] : null;
}
function favoriteKey(user) { return user ? "odau-saved-" + user.uid : "odau-saved"; }
function readSavedRooms(key = "odau-saved") {
  try {
    const value = JSON.parse(localStorage.getItem(key) || "[]");
    return new Set(Array.isArray(value) ? value.filter((id) => typeof id === "string") : []);
  } catch {
    return new Set();
  }
}
const saved = readSavedRooms();

function saveRooms() {
  try {
    localStorage.setItem(favoriteKey(currentUser), JSON.stringify([...saved]));
  } catch {
    showToast("Trình duyệt không cho phép lưu tin trên thiết bị này.");
  }
}

function showToast(message) {
  const toast = $("#toast");
  toast.textContent = message;
  toast.classList.add("visible");
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => toast.classList.remove("visible"), 3200);
}

function escapeHtml(value = "") {
  return String(value).replace(/[&<>"']/g, (char) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" })[char]);
}

function distanceKm(room) {
  if (!userLocation || typeof room.latitude !== "number" || typeof room.longitude !== "number" ||
      !Number.isFinite(room.latitude) || !Number.isFinite(room.longitude) ||
      Math.abs(room.latitude) > 90 || Math.abs(room.longitude) > 180) return null;
  const rad = (value) => value * Math.PI / 180;
  const dLat = rad(Number(room.latitude) - userLocation.latitude);
  const dLon = rad(Number(room.longitude) - userLocation.longitude);
  const a = Math.sin(dLat / 2) ** 2 + Math.cos(rad(userLocation.latitude)) * Math.cos(rad(Number(room.latitude))) * Math.sin(dLon / 2) ** 2;
  const bounded = Math.min(1, Math.max(0, a));
  return 6371 * 2 * Math.atan2(Math.sqrt(bounded), Math.sqrt(1 - bounded));
}

function normalizeSearch(value) {
  return String(value).normalize("NFD").replace(/[\u0300-\u036f]/g, "")
    .replace(/đ/g, "d").replace(/Đ/g, "D").toLocaleLowerCase("vi").trim();
}

function filteredRooms() {
  const term = normalizeSearch($("#searchInput").value);
  const maxPrice = Number($("#priceFilter").value);
  const list = rooms.filter((room) => {
    const matchesText = !term || normalizeSearch(`${room.title || ""} ${room.address || ""}`).includes(term);
    const price = Number(room.monthlyPrice || 0);
    return matchesText && (!maxPrice || price <= maxPrice) && (!savedOnly || saved.has(room.id));
  });
  const sort = $("#sortSelect").value;
  if (sort === "price-asc") list.sort((a, b) => Number(a.monthlyPrice) - Number(b.monthlyPrice));
  if (sort === "price-desc") list.sort((a, b) => Number(b.monthlyPrice) - Number(a.monthlyPrice));
  if (sort === "distance") list.sort((a, b) => (distanceKm(a) ?? Infinity) - (distanceKm(b) ?? Infinity));
  if (sort === "recent") list.sort((a, b) => (b.createdAt?.seconds || 0) - (a.createdAt?.seconds || 0));
  return list;
}

function renderRooms() {
  const list = filteredRooms();
  $("#roomCount").textContent = String(rooms.length).padStart(2, "0");
  resultsLabel.textContent = `${list.length} phòng phù hợp${isFirebaseConfigured ? "" : " · Dữ liệu minh họa"}`;
  roomGrid.replaceChildren();
  emptyState.classList.toggle("hidden", list.length > 0);
  if (!isFirebaseConfigured) {
    loadError.textContent = "Website đang ở chế độ xem trước. Đăng ký ứng dụng Web trong Firebase và cập nhật web/firebase-config.js để tải tin thật, đăng nhập và đăng phòng.";
    loadError.classList.remove("hidden");
  } else loadError.classList.add("hidden");

  list.forEach((room, index) => {
    const distance = distanceKm(room);
    const card = document.createElement("article");
    card.className = "room-card";
    card.innerHTML = `<div class="room-visual palette-${index % 4}"><span class="visual-sun"></span><span class="visual-window"></span><span class="visual-bed"></span><span class="room-tag">${room.demo ? "TIN MINH HỌA" : "ĐANG CHO THUÊ"}</span><button class="favorite-button ${saved.has(room.id) ? "saved" : ""}" aria-label="Lưu tin" aria-pressed="${saved.has(room.id)}">${saved.has(room.id) ? "♥" : "♡"}</button></div><div class="room-info"><div class="room-location"><span>⌖</span>${escapeHtml(room.address || "Chưa có địa chỉ")}</div><h3><button class="room-title" type="button">${escapeHtml(room.title || "Phòng trọ")}</button></h3><div class="room-card-bottom"><span class="room-price">${currency.format(Number(room.monthlyPrice || 0))} <small>₫ / tháng</small></span><span class="room-distance">${distance == null ? "Xem chi tiết ↗" : `${distance.toFixed(1)} km`}</span></div></div>`;
    const photo = roomPhotoSource(room, index);
    if (photo) {
      const image = document.createElement("img");
      image.className = "room-photo";
      image.src = photo;
      image.alt = room.demo ? "Ảnh phòng minh họa" : "Ảnh phòng " + (room.title || "");
      image.loading = "lazy";
      image.addEventListener("error", () => image.remove(), { once: true });
      card.querySelector(".room-visual").prepend(image);
    }
    card.querySelector(".favorite-button").addEventListener("click", (event) => {
      event.stopPropagation();
      toggleFavorite(room.id);
    });
    card.addEventListener("click", () => showRoomDetails(room));
    roomGrid.append(card);
  });
}

function toggleFavorite(id) {
  const added = !saved.has(id);
  if (added) saved.add(id); else saved.delete(id);
  saveRooms();
  renderRooms();
  const user = currentUser;
  if (!user || !db || id.startsWith("demo-")) return;
  const reference = doc(db, "Users", user.uid, "Favorites", id);
  const write = added ? setDoc(reference, { createdAt: serverTimestamp() }) : deleteDoc(reference);
  write.catch(() => {
    if (currentUser?.uid !== user.uid || saved.has(id) !== added) return;
    if (added) saved.delete(id); else saved.add(id);
    saveRooms(); renderRooms();
    showToast("Không đồng bộ được phòng đã lưu. Kiểm tra kết nối và quyền Firebase.");
  });
}

function syncFavorites(user) {
  if (unsubscribeFavorites) { unsubscribeFavorites(); unsubscribeFavorites = null; }
  saved.clear();
  for (const id of readSavedRooms(favoriteKey(user))) saved.add(id);
  if (!user || !db) { renderRooms(); return; }
  const guest = [...readSavedRooms()].filter((id) => !id.startsWith("demo-") && !id.includes("/"));
  for (const id of guest) saved.add(id);
  saveRooms();
  for (let start = 0; start < guest.length; start += 400) {
    const part = guest.slice(start, start + 400);
    const batch = writeBatch(db);
    for (const id of part) batch.set(doc(db, "Users", user.uid, "Favorites", id), { createdAt: serverTimestamp() });
    batch.commit().then(() => {
      const remaining = readSavedRooms();
      for (const id of part) remaining.delete(id);
      try { localStorage.setItem("odau-saved", JSON.stringify([...remaining])); } catch { /* storage unavailable */ }
    }).catch(() => showToast("Chưa chuyển được các phòng đã lưu vào tài khoản."));
  }
  unsubscribeFavorites = onSnapshot(collection(db, "Users", user.uid, "Favorites"), (snapshot) => {
    if (currentUser?.uid !== user.uid) return;
    if (snapshot.metadata.fromCache && !snapshot.metadata.hasPendingWrites) return;
    saved.clear();
    for (const entry of snapshot.docs) saved.add(entry.id);
    saveRooms(); renderRooms();
  }, () => showToast("Không tải được phòng đã lưu từ Firebase."));
  renderRooms();
}

async function loadRooms() {
  if (!isFirebaseConfigured) {
    rooms = demoRooms;
    renderRooms();
    return;
  }
  resultsLabel.textContent = "Đang tải danh sách phòng...";
  loadError.classList.add("hidden");
  try {
    const snapshot = await getDocs(query(collection(db, "Rooms"), where("active", "==", true)));
    rooms = snapshot.docs.map((roomDoc) => ({ id: roomDoc.id, ...roomDoc.data() }));
    renderRooms();
  } catch (error) {
    rooms = [];
    renderRooms();
    loadError.textContent = `Không tải được danh sách phòng (${error.code || "lỗi kết nối"}). Kiểm tra Firestore Rules và cấu hình Firebase.`;
    loadError.classList.remove("hidden");
  }
}

function showRoomDetails(room) {
  const distance = distanceKm(room);
  const actions = room.demo ? "<p>Đây là tin minh họa, không có số liên hệ thật.</p>" : `<div class="detail-actions"><a class="button button-outline" target="_blank" rel="noreferrer" href="https://www.google.com/maps/search/?api=1&query=${encodeURIComponent(`${room.latitude ?? ""},${room.longitude ?? ""}`)}">Xem trên bản đồ</a><a class="button button-primary" href="tel:${encodeURIComponent(room.phone || "")}">Gọi chủ phòng</a></div>`;
  $("#detailContent").innerHTML = `<div class="eyebrow muted-eyebrow">${room.demo ? "TIN MINH HỌA" : "CHI TIẾT PHÒNG"}</div><h2>${escapeHtml(room.title || "Phòng trọ")}</h2><p>⌖ ${escapeHtml(room.address || "Chưa có địa chỉ")}</p><div class="detail-price">${currency.format(Number(room.monthlyPrice || 0))} ₫ <small>/ tháng</small></div>${distance == null ? "" : `<p>Cách vị trí của bạn khoảng ${distance.toFixed(1)} km.</p>`}${actions}`;
  const photo = roomPhotoSource(room, Math.max(0, rooms.indexOf(room)));
  if (photo) {
    const image = document.createElement("img");
    image.className = "detail-photo";
    image.src = photo;
    image.alt = room.demo ? "Ảnh minh họa" : "Ảnh phòng";
    image.addEventListener("error", () => image.remove(), { once: true });
    $("#detailContent").prepend(image);
  }
  detailDialog.showModal();
}

function updateAuthUI(user) {
  currentUser = user;
  syncFavorites(user);
  const authButton = $("#authButton");
  const userChip = $("#userChip");
  $("#manageButton").classList.toggle("hidden", !user);
  if (user) {
    authButton.classList.add("hidden");
    userChip.classList.remove("hidden");
    userChip.textContent = (user.displayName || user.email || "B").slice(0, 1).toLocaleUpperCase("vi");
    userChip.title = `${user.email} · Nhấn để đăng xuất`;
  } else {
    authButton.classList.remove("hidden");
    userChip.classList.add("hidden");
  }
}

function setAuthMode(mode) {
  authMode = mode;
  const registering = mode === "register";
  $("#authTitle").textContent = registering ? "Tạo tài khoản" : "Đăng nhập";
  $("#authDescription").textContent = registering ? "Tham gia cộng đồng tìm và cho thuê phòng." : "Đăng nhập để lưu tin và đăng phòng cho thuê.";
  $("#authSubmit").textContent = registering ? "Đăng ký" : "Đăng nhập";
  $("#toggleAuth").textContent = registering ? "Đã có tài khoản? Đăng nhập" : "Chưa có tài khoản? Đăng ký";
  $("#nameField").classList.toggle("hidden", !registering);
  $("#phoneField").classList.toggle("hidden", !registering);
  authForm.elements.password.autocomplete = registering ? "new-password" : "current-password";
  authForm.elements.name.required = registering;
  authForm.elements.phone.required = registering;
}

function promptLogin() {
  if (!isFirebaseConfigured) {
    showToast("Cần cấu hình Firebase Web trước khi sử dụng tài khoản.");
    return;
  }
  if (!auth) {
    showToast("Firebase chưa kết nối. Hãy kiểm tra mạng và tải lại trang.");
    return;
  }
  setAuthMode("login");
  authDialog.showModal();
}

function getPosition() {
  return new Promise((resolve, reject) => {
    if (!navigator.geolocation) return reject(new Error("Trình duyệt không hỗ trợ định vị."));
    navigator.geolocation.getCurrentPosition((position) => resolve({ latitude: position.coords.latitude, longitude: position.coords.longitude }), reject, { enableHighAccuracy: true, timeout: 12000, maximumAge: 60000 });
  });
}

$("#searchButton").addEventListener("click", () => { renderRooms(); $("#rooms").scrollIntoView({ behavior: "smooth" }); });
$("#savedButton").addEventListener("click", () => {
  savedOnly = !savedOnly;
  $("#savedButton").setAttribute("aria-pressed", String(savedOnly));
  $("#savedButton").textContent = savedOnly ? "Xem tất cả phòng" : "♡ Phòng đã lưu";
  renderRooms();
  $("#rooms").scrollIntoView({ behavior: "smooth" });
});
$("#searchInput").addEventListener("input", renderRooms);
$("#priceFilter").addEventListener("change", renderRooms);
$("#sortSelect").addEventListener("change", async () => {
  if ($("#sortSelect").value === "distance" && !userLocation) {
    try {
      userLocation = await getPosition();
    } catch {
      $("#sortSelect").value = "recent";
      showToast("Chưa lấy được vị trí. Hãy cấp quyền vị trí cho website.");
    }
  }
  renderRooms();
});
$("#clearFilters").addEventListener("click", () => { $("#searchInput").value = ""; $("#priceFilter").value = "0"; renderRooms(); });
$("#nearbyButton").addEventListener("click", async () => {
  const button = $("#nearbyButton");
  button.disabled = true;
  button.innerHTML = "⌖ Đang xác định vị trí...";
  try {
    userLocation = await getPosition();
    $("#sortSelect").value = "distance";
    renderRooms();
    showToast("Đã sắp xếp phòng theo khoảng cách gần bạn.");
  } catch (error) {
    showToast(error.code === 1 ? "Bạn chưa cấp quyền vị trí cho website." : "Chưa lấy được vị trí. Hãy thử lại trong trình duyệt.");
  } finally {
    button.disabled = false;
    button.innerHTML = "<span>⌖</span> Tìm phòng gần tôi nhất";
  }
});

$("#authButton").addEventListener("click", promptLogin);
$("#userChip").addEventListener("click", async () => {
  if (currentUser && confirm(`Đăng xuất tài khoản ${currentUser.email}?`)) await signOut(auth);
});
$("#toggleAuth").addEventListener("click", () => setAuthMode(authMode === "login" ? "register" : "login"));

authForm.addEventListener("submit", async (event) => {
  event.preventDefault();
  const submit = $("#authSubmit");
  submit.disabled = true;
  const form = new FormData(authForm);
  const email = String(form.get("email")).trim();
  const password = String(form.get("password"));
  try {
    if (authMode === "register") {
      const credential = await createUserWithEmailAndPassword(auth, email, password);
      await setDoc(doc(db, "Users", credential.user.uid), { fullName: String(form.get("name")).trim(), email, phone: String(form.get("phone")).trim(), role: "User" });
    } else await signInWithEmailAndPassword(auth, email, password);
    authDialog.close();
    authForm.reset();
    showToast(authMode === "register" ? "Tạo tài khoản thành công." : "Đăng nhập thành công.");
  } catch (error) {
    showToast(error.code === "auth/email-already-in-use" ? "Email này đã được đăng ký." : error.code === "auth/invalid-credential" ? "Email hoặc mật khẩu chưa đúng." : error.message || "Không thể xác thực tài khoản.");
  } finally { submit.disabled = false; }
});

$("#postButton").addEventListener("click", () => {
  if (!isFirebaseConfigured) return showToast("Hãy hoàn tất cấu hình Firebase Web để đăng tin.");
  if (!currentUser) return promptLogin();
  openRoomForm();
});
$("#useLocation").addEventListener("click", async () => {
  try {
    const position = await getPosition();
    postForm.elements.latitude.value = position.latitude.toFixed(6);
    postForm.elements.longitude.value = position.longitude.toFixed(6);
    showToast("Đã điền tọa độ vị trí hiện tại.");
    if (!$("#locationMap").classList.contains("hidden")) await openLocationMap();
  } catch { showToast("Không lấy được vị trí. Bạn có thể nhập tọa độ thủ công."); }
});

function selectPosition(latitude, longitude) {
  postForm.elements.latitude.value = Number(latitude).toFixed(6);
  postForm.elements.longitude.value = Number(longitude).toFixed(6);
  $("#mapHint").textContent = "Đã chọn vị trí " + latitude.toFixed(6) + ", " + longitude.toFixed(6);
}

function openRoomForm(room = null) {
  photoRevision++;
  editingRoom = room;
  photoData = null;
  photoTask = null;
  postForm.reset();
  $("#photoPreview").classList.add("hidden");
  $("#photoPreview").removeAttribute("src");
  $("#removePhotoLabel").classList.toggle("hidden", !room?.imageData);
  $("#locationMap").classList.add("hidden");
  $("#mapHint").textContent = "Chọn vị trí trên bản đồ hoặc nhập tọa độ bên dưới.";
  $("#postTitle").textContent = room ? "Sửa tin cho thuê" : "Đăng tin cho thuê";
  $("#saveRoom").textContent = room ? "Lưu thay đổi" : "Đăng tin phòng";
  if (room) {
    for (const key of ["title", "address", "phone", "latitude", "longitude"]) postForm.elements[key].value = room[key] ?? "";
    postForm.elements.price.value = room.monthlyPrice ?? "";
    if (room.imageData && roomPhotoSource(room)) {
      $("#photoPreview").src = room.imageData;
      $("#photoPreview").classList.remove("hidden");
    }
  }
  postDialog.showModal();
}

$("#roomPhoto").addEventListener("change", () => {
  const revision = ++photoRevision;
  const file = $("#roomPhoto").files[0];
  photoData = null;
  photoTask = null;
  $("#photoPreview").classList.add("hidden");
  if (!file) return;
  photoTask = compressRoomPhoto(file).then((data) => {
    if (revision !== photoRevision) return null;
    photoData = data;
    $("#removePhoto").checked = false;
    $("#photoPreview").src = data;
    $("#photoPreview").classList.remove("hidden");
    return data;
  });
  photoTask.catch((error) => showToast(error.message));
});
$("#removePhoto").addEventListener("change", () => {
  if ($("#removePhoto").checked) $("#photoPreview").classList.add("hidden");
  else if (photoData || editingRoom?.imageData) {
    $("#photoPreview").src = photoData || editingRoom.imageData;
    $("#photoPreview").classList.remove("hidden");
  }
});

async function openLocationMap() {
  const container = $("#locationMap");
  container.classList.remove("hidden");
  try {
    await showLocationMap(container, postForm.elements.latitude.value, postForm.elements.longitude.value, selectPosition);
  } catch {
    container.classList.add("hidden");
    showToast("Không tải được bản đồ. Bạn có thể nhập tọa độ.");
  }
}
$("#openMap").addEventListener("click", openLocationMap);

postForm.addEventListener("submit", async (event) => {
  event.preventDefault();
  if (!currentUser) return promptLogin();
  const submit = $("#saveRoom");
  submit.disabled = true;
  const form = new FormData(postForm);
  try {
    if (photoTask) await photoTask;
    const fields = {
      title: String(form.get("title")).trim(),
      address: String(form.get("address")).trim(),
      phone: String(form.get("phone")).trim(),
      monthlyPrice: Number(form.get("price")),
      latitude: Number(form.get("latitude")),
      longitude: Number(form.get("longitude"))
    };
    if ($("#removePhoto").checked && editingRoom) fields.imageData = deleteField();
    else if (photoData) fields.imageData = photoData;
    if (editingRoom) {
      await updateDoc(doc(db, "Rooms", editingRoom.id), fields);
    } else {
      await addDoc(collection(db, "Rooms"), {
        ...fields, ownerId: currentUser.uid, active: true, createdAt: serverTimestamp()
      });
    }
    const wasEditing = Boolean(editingRoom);
    postDialog.close();
    postForm.reset();
    showToast(wasEditing ? "Đã lưu thay đổi." : "Đăng tin thành công.");
    await loadRooms();
    if (wasEditing) await loadMyRooms();
    else $("#rooms").scrollIntoView({ behavior: "smooth" });
  } catch (error) {
    showToast(error.code === "permission-denied" ? "Firestore Rules chưa cho phép thao tác." : error.message || "Chưa lưu được tin.");
  } finally { submit.disabled = false; }
});

async function loadMyRooms() {
  if (!currentUser || !db) return;
  const container = $("#myRooms");
  container.textContent = "Đang tải tin...";
  try {
    const snapshot = await getDocs(query(collection(db, "Rooms"), where("ownerId", "==", currentUser.uid)));
    container.replaceChildren();
    if (snapshot.empty) { container.textContent = "Bạn chưa đăng tin nào."; return; }
    snapshot.forEach((entry) => {
      const room = { ...entry.data(), id: entry.id };
      const row = document.createElement("div");
      row.className = "my-room";
      const title = document.createElement("strong");
      title.textContent = (room.title || "Phòng trọ") + (room.active ? "" : " · Đã ẩn");
      row.append(title);
      const controls = document.createElement("div");
      controls.className = "map-controls";
      const action = (label, handler) => {
        const button = document.createElement("button");
        button.type = "button";
        button.className = "button button-outline";
        button.textContent = label;
        button.addEventListener("click", async () => {
          button.disabled = true;
          try { await handler(); }
          catch (error) { showToast(error.message || "Không thực hiện được thao tác."); }
          finally { button.disabled = false; }
        });
        controls.append(button);
      };
      action("Sửa", () => { $("#manageDialog").close(); openRoomForm(room); });
      action(room.active ? "Ẩn tin" : "Hiện tin", async () => {
        await updateDoc(doc(db, "Rooms", room.id), { active: !room.active });
        await loadMyRooms(); await loadRooms();
      });
      action("Xóa", async () => {
        if (!confirm("Xóa vĩnh viễn tin này?")) return;
        await deleteDoc(doc(db, "Rooms", room.id));
        await loadMyRooms(); await loadRooms();
      });
      row.append(controls);
      container.append(row);
    });
  } catch (error) { container.textContent = "Không tải được tin của bạn."; showToast(error.message || "Lỗi tải tin."); }
}
$("#manageButton").addEventListener("click", async () => {
  if (!currentUser) return promptLogin();
  $("#manageDialog").showModal();
  await loadMyRooms();
});

async function initializeFirebase() {
  try {
    const [appSdk, authSdk, firestoreSdk] = await Promise.all([
      import("https://www.gstatic.com/firebasejs/13.4.0/firebase-app.js"),
      import("https://www.gstatic.com/firebasejs/13.4.0/firebase-auth.js"),
      import("https://www.gstatic.com/firebasejs/13.4.0/firebase-firestore.js")
    ]);
    ({ createUserWithEmailAndPassword, signInWithEmailAndPassword, signOut } = authSdk);
    ({ collection, getDocs, query, where, addDoc, setDoc, doc, serverTimestamp, updateDoc, deleteDoc, deleteField, onSnapshot, writeBatch } = firestoreSdk);
    const app = appSdk.initializeApp(firebaseConfig);
    db = firestoreSdk.getFirestore(app);
    auth = authSdk.getAuth(app);
    authSdk.onAuthStateChanged(auth, updateAuthUI);
    await loadRooms();
  } catch {
    resultsLabel.textContent = "Chưa thể tải danh sách phòng.";
    loadError.textContent = "Không kết nối được Firebase. Kiểm tra mạng và tải lại trang.";
    loadError.classList.remove("hidden");
    emptyState.classList.add("hidden");
  }
}

if (isFirebaseConfigured) {
  initializeFirebase();
} else {
  rooms = demoRooms;
  renderRooms();
}
