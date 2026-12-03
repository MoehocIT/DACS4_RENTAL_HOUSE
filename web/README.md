# Website Ở Đâu

Website tĩnh cho project tìm phòng trọ. Danh sách phòng dùng Firestore `Rooms`, cùng collection với ứng dụng Android. Website hỗ trợ tìm kiếm, lọc giá, định vị/sắp xếp phòng gần bạn, đăng nhập/đăng ký và đăng tin.

## Chạy xem giao diện

1. Mở thư mục gốc project trong VS Code.
2. Cài extension **Live Server**.
3. Nhấp phải `web/index.html` → **Open with Live Server**.

Trước khi kết nối Firebase, website hiển thị vài tin **minh họa**. Những tin này không được lưu hoặc đăng lên Firebase.

## Kết nối Firebase

1. Mở Firebase Console của project `dacs3-6315798b` → **Project settings** → **General** → **Your apps** → **Add app** → chọn biểu tượng Web.
2. Đăng ký web app (không cần bật Firebase Hosting ở bước này). Sao chép giá trị `appId` trong cấu hình Firebase.
3. Dán `appId` vào `web/firebase-config.js`, thay cho `REPLACE_WITH_WEB_APP_ID`.
4. Trong Firebase Console → **Authentication** → **Sign-in method**, bật **Email/Password**.
5. Đảm bảo đã triển khai Firestore Rules trong `firestore.rules` cho project Firebase. Quy tắc hiện tại cho phép đọc tin đang hoạt động và yêu cầu đăng nhập để đăng tin.
6. Tải lại website qua Live Server. Tin phòng từ app Android sẽ xuất hiện trên web; tin đăng trên web cũng ghi vào collection `Rooms`.

## Đưa website lên Firebase Hosting

Project đã có cấu hình Hosting với thư mục xuất bản `web`. Sau khi cài Firebase CLI và đăng nhập bằng tài khoản có quyền trên Firebase project:

```powershell
firebase deploy --only hosting
```

Thêm domain Hosting vào **Authentication → Settings → Authorized domains** nếu muốn dùng đăng nhập trên website đã triển khai.
