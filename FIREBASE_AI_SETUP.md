# Bật trò chuyện AI

App dùng Firebase AI Logic với Gemini Developer API. Không cần chép Gemini API key vào app.

## Cấu hình Firebase

1. Mở Firebase Console của project `dacs3-6315798b` → **AI Services → AI Logic** và hoàn tất **Get started**.
2. Chọn **Gemini Developer API** làm provider.
3. AI Logic hiện yêu cầu App Check. Bản debug của app dùng debug provider; chạy app, lấy debug token trong Logcat, rồi đăng ký token ở **App Check → Apps → Manage debug tokens**.
4. Khi phát hành, cấu hình Play Integrity trong Firebase App Check và đăng ký SHA-256 của ứng dụng. Không dùng debug token trong bản release.

## Trong ứng dụng

- Mở mục **Trợ lý AI** ở thanh điều hướng.
- Chat hỗ trợ các câu hỏi về ngân sách, xem phòng và hợp đồng thuê.
- Lịch sử chỉ nằm trong bộ nhớ của màn hình hiện tại; nút **Cuộc trò chuyện mới** xóa ngữ cảnh trước đó.
- Trợ lý không truy vấn tin phòng cụ thể và sẽ hướng người dùng tới mục **Nhà/phòng** để xem danh sách thật.

Firebase AI Logic có thể gửi nội dung tin nhắn tới Gemini để tạo câu trả lời. Tránh nhập mật khẩu hoặc dữ liệu cá nhân nhạy cảm.
