# Cấu hình tin phòng Firebase

App dùng collection `Rooms` trong Cloud Firestore. Mỗi tin có các trường:

| Trường | Kiểu | Ghi chú |
| --- | --- | --- |
| `title` | string | 5–100 ký tự |
| `address` | string | 5–200 ký tự |
| `phone` | string | Số liên hệ công khai |
| `monthlyPrice` | number | Giá thuê VNĐ mỗi tháng |
| `latitude` | number | Vĩ độ từ -90 đến 90 |
| `longitude` | number | Kinh độ từ -180 đến 180 |
| `ownerId` | string | UID Firebase Auth của chủ tin |
| `active` | boolean | `true` để hiển thị công khai |
| `createdAt` | timestamp | Ghi bằng `FieldValue.serverTimestamp()` |

Màn hình Trang chủ và Nhà/phòng đọc các tin `active == true`. Người dùng cần đăng nhập để đăng tin. Tọa độ có thể lấy từ vị trí thiết bị hoặc nhập trực tiếp. Chạm vào tin để xem số liên hệ và gọi chủ tin.

## Áp dụng Firestore Rules

File `firestore.rules` giới hạn người dùng chỉ đọc/ghi hồ sơ của chính họ; tin phòng đang hoạt động được đọc công khai, còn sửa/xóa chỉ dành cho chủ tin. Rules được trỏ từ `firebase.json` và project mặc định trong `.firebaserc`.

Sau khi cài Firebase CLI và đăng nhập đúng tài khoản có quyền với project, áp dụng rules bằng:

```sh
firebase deploy --only firestore:rules
```

Rules trong thư mục này chưa được tự động triển khai lên Firebase Console. Cần triển khai trước khi kiểm thử đọc/đăng tin trên thiết bị.
