# Website Ở Đâu

Website tĩnh cho project tìm phòng trọ. Danh sách phòng dùng Firestore `Rooms`, cùng collection với ứng dụng Android. Website hỗ trợ tìm kiếm, lọc giá, định vị/sắp xếp phòng gần bạn, đăng nhập/đăng ký và đăng tin.

## Chạy xem giao diện

1. Mở thư mục gốc project trong VS Code.
2. Cài extension **Live Server**.
3. Nhấp phải `web/index.html` → **Open with Live Server**.

Trước khi kết nối Firebase, website hiển thị vài tin **minh họa**. Những tin này không được lưu hoặc đăng lên Firebase.

## Ảnh, bản đồ và quản lý tin

- Khi đăng hoặc sửa tin, bạn có thể chọn ảnh từ máy. Ảnh được nén thành JPEG và lưu cùng tin trong Firestore, tối đa 200.000 ký tự sau khi mã hóa.
- Chọn **Chọn trên bản đồ** rồi bấm vào vị trí phòng. Bản đồ dùng Leaflet và OpenStreetMap, cần kết nối Internet. Bạn cũng có thể lấy vị trí hiện tại hoặc nhập tọa độ.
- Sau khi đăng nhập, chọn **Tin của tôi** để sửa, ẩn, hiện hoặc xóa tin. Xóa tin sẽ hỏi xác nhận.
- Ảnh trên các tin minh họa lấy từ bộ ảnh nội thất trong project. Tin thật chưa có ảnh sẽ dùng hình minh họa mặc định.
- Ứng dụng Android hiển thị ảnh từ web trong danh sách và chi tiết phòng sau khi đồng bộ Firestore.
- Khi đăng tin trên Android, bạn cũng có thể chọn ảnh từ máy. Website hiển thị ảnh đó từ cùng trường `imageData`.
- Trong Android, mở **Nhà/phòng → Tin của tôi** để sửa, ẩn, hiện hoặc xóa tin.
- Chạm trái tim để lưu phòng. Mở **Nhà/phòng → Phòng đã lưu** trên Android hoặc **Phòng đã lưu** trên web để xem lại.
- Khi đăng nhập cùng tài khoản, các phòng đã lưu được đồng bộ qua Firestore. Phòng lưu khi chưa đăng nhập được chuyển vào tài khoản khi kết nối thành công. Cần triển khai Firestore Rules mới.

Sau khi cấu hình Firebase Web, triển khai quy tắc Firestore mới từ thư mục gốc bằng lệnh dưới đây. Nếu chưa cài Firebase CLI, xem hướng dẫn cài đặt Firebase CLI trước.

```powershell
firebase deploy --only firestore:rules
```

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
