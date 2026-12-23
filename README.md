 # Tizen Voice

Ứng dụng cho Google TV / Android TV: đọc câu bạn nói với Google Assistant (qua quyền Trợ năng) và chuyển lệnh liên quan đến YouTube sang TizenTube Cobalt.

## Tính năng
- "mở youtube" mở TizenTube.
- "mở nhạc Sơn Tùng trên youtube" tìm "nhạc sơn tùng" trên TizenTube.
- Hỏi giờ, thời tiết, chỉnh âm lượng: Assistant xử lý như thường.
- Chế độ Mở rộng (mặc định): câu có "video", "nhạc", "xem", "nghe"... cũng chuyển sang TizenTube.
- Lịch sử lệnh, tạm dừng điều hướng, chỉnh thời gian chờ.

## Cài đặt
1. Cài [TizenTube Cobalt](https://github.com/reisxd/TizenTubeCobalt/releases/latest).
2. Tải file `TizenVoice-<phiên bản>.apk` ở mục **Releases** của trang này rồi cài lên TV.
   Nếu đang dùng bản cũ hơn 3.1, hãy gỡ một lần trước.
3. Mở Tizen Voice > **Mở cài đặt trợ năng** > bật **Tizen Voice**.

Nếu TV ẩn menu trợ năng, dùng adb:

    adb connect <IP-của-TV>
    adb shell settings get secure enabled_accessibility_services

Nếu lệnh trên trả về `null`:

    adb shell settings put secure enabled_accessibility_services com.giongnoi.tizentube/com.giongnoi.tizentube.VoiceService
    adb shell settings put secure accessibility_enabled 1

Nếu trả về tên dịch vụ khác, nối thêm vào sau bằng dấu `:` để không tắt dịch vụ cũ.

## Quyền riêng tư
Dịch vụ trợ năng chỉ đọc chữ trên màn hình Google Assistant. Lịch sử lưu ngay trên TV, app chỉ dùng mạng để kiểm tra và tải bản cập nhật từ GitHub.

## Lưu ý
- Việc đọc chữ phụ thuộc giao diện Assistant trên từng TV. Nếu không nhận, mở app > **Chữ đọc được (sửa lỗi)**.
- Đây là dự án cá nhân, không liên kết với Google, Samsung hay TizenTube.
