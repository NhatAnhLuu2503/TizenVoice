# Tizen Voice

Ứng dụng cho Google TV / Android TV: đọc câu bạn nói với Google Assistant (qua quyền Trợ năng) và chuyển lệnh liên quan đến YouTube sang TizenTube Cobalt.

## Tính năng
- "mở youtube" mở TizenTube. "mở nhạc Sơn Tùng trên youtube" tìm "nhạc sơn tùng".
- Hỏi giờ, thời tiết, chỉnh âm lượng: Assistant xử lý như thường.
- Chế độ Mở rộng (mặc định): câu có "video", "nhạc", "xem", "nghe"... cũng chuyển sang TizenTube.
- **Trang chủ**: thẻ trạng thái, nút Nói để tìm, Mở TizenTube, Tạm dừng (30 phút, 1 giờ hoặc số phút tuỳ ý), Lặp lại lần cuối, gợi ý nhanh và ô tìm nhanh.
- **Yêu thích** và **Lịch sử**: nhấn giữ một dòng trong Lịch sử để thêm vào Yêu thích. Có mục "Tìm nhiều nhất".
- **Từ khoá**: từ luôn chuyển sang TizenTube, từ luôn để Assistant xử lý, lệnh tắt, sửa từ nhận sai, chặn từ, và thử một câu trước khi dùng.
- **Giao diện**: thẻ kính mờ, phẳng hoặc viền; màu nhấn; hình nền; bo góc; cỡ chữ; mật độ; thanh điều hướng bên trái hoặc bên dưới; nền đen OLED.
- **Cài đặt**: giờ yên tĩnh, khoá PIN, sao lưu và khôi phục bằng mã, cập nhật từ GitHub Releases.

## Cài đặt
1. Cài [TizenTube Cobalt](https://github.com/reisxd/TizenTubeCobalt/releases/latest).
2. Tải file `TizenVoice-<phiên bản>.apk` ở mục **Releases** của trang này rồi cài lên TV.
   Nếu đang dùng bản cũ hơn 3.1, hãy gỡ một lần trước.
3. Mở Tizen Voice, chọn **Bật trợ năng cho Tizen Voice** ở Trang chủ (hoặc **Trợ giúp > Cài đặt trợ năng**), rồi bật **Tizen Voice**.

Nếu TV ẩn menu trợ năng, dùng adb:

    adb connect <IP-của-TV>
    adb shell settings get secure enabled_accessibility_services

Nếu lệnh trên trả về `null`:

    adb shell settings put secure enabled_accessibility_services com.giongnoi.tizentube/com.giongnoi.tizentube.VoiceService
    adb shell settings put secure accessibility_enabled 1

Nếu trả về tên dịch vụ khác, nối thêm vào sau bằng dấu `:` để không tắt dịch vụ cũ.

## Quyền riêng tư
Dịch vụ trợ năng chỉ đọc chữ trên màn hình Google Assistant. Lịch sử và cài đặt lưu ngay trên TV. App chỉ dùng mạng để kiểm tra và tải bản cập nhật từ GitHub.

## Lưu ý
- Việc đọc chữ phụ thuộc giao diện Assistant trên từng TV. Nếu không nhận, mở app > **Trợ giúp** > xem mục **Chữ đọc được từ Assistant** để sửa lỗi.
- Đây là dự án cá nhân, không liên kết với Google, Samsung hay TizenTube.
