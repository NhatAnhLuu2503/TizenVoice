# Giọng nói TizenTube

## 1. Tạo file APK (miễn phí, qua GitHub)
1. Giải nén file zip. Đăng nhập github.com, tạo repository mới.
2. Tải toàn bộ nội dung thư mục `GiongNoiTizenTube` lên (cả thư mục ẩn `.github`).
   Nếu trình duyệt bỏ qua `.github`: bấm Add file > Create new file, đặt tên
   `.github/workflows/build.yml`, rồi dán nội dung file đó vào.
3. Mở tab Actions > Build APK > Run workflow (nếu chưa tự chạy).
4. Khi có dấu xanh, tải mục `GiongNoiTizenTube-apk`, giải nén được `app-debug.apk`.

## 2. Cài lên Google TV
- Cài TizenTube Cobalt trước (github.com/reisxd/TizenTubeCobalt).
- Chép APK qua USB hoặc dùng app Send files to TV, rồi cài.
- Mở app > Mở cài đặt Trợ năng > bật "Giọng nói TizenTube".

Nếu TV không cho bật (bị mờ hoặc không thấy), dùng máy tính có adb:

    adb connect <IP-của-TV>
    adb shell settings get secure enabled_accessibility_services

Nếu lệnh trên trả về `null`:

    adb shell settings put secure enabled_accessibility_services com.giongnoi.tizentube/com.giongnoi.tizentube.VoiceService
    adb shell settings put secure accessibility_enabled 1

Nếu trả về tên dịch vụ khác, nối thêm vào sau, cách nhau bằng dấu `:` để không tắt dịch vụ cũ.

## 3. Cách hoạt động
| Bạn nói | Kết quả |
|---|---|
| bây giờ là mấy giờ, thời tiết | Assistant trả lời như thường |
| mở youtube | mở TizenTube |
| mở nhạc Sơn Tùng trên youtube | TizenTube tìm "nhạc sơn tùng" |
| xem phim hoạt hình | TizenTube tìm "phim hoạt hình" |

Muốn đổi từ khoá thì sửa `Command.java`.

## 4. Nếu không chạy
Mở app, xem phần chữ đã đọc được sau khi thử nói. Chụp màn hình phần đó gửi lại để chỉnh.
Nếu vẫn "Chưa đọc được chữ nào" thì có thể Assistant trên TV đó không cho đọc chữ,
hoặc dùng gói khác với `com.google.android.katniss`.
