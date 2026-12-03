# Sổ chi tiêu

Ứng dụng ghi chi tiêu hằng ngày cho Android. Kotlin, Jetpack Compose, Room. Dữ liệu lưu offline trên máy.

## Tính năng (bản đầu)
- Thêm, sửa, xóa khoản chi/thu; chọn danh mục, ngày, ghi chú
- Nhập tiền nhanh: gõ `50k`, `1.5tr`, `2m`, hoặc dùng nút `000` / `k` / `tr`
- Danh mục có biểu tượng và màu, tự thêm/sửa/xóa (không xóa được nếu đã có giao dịch)
- Danh sách theo ngày, chuyển tháng, tổng thu / chi / số dư
- Giao diện sáng/tối theo hệ thống, tiền VND không số thập phân

## Cách chạy
1. Mở thư mục này bằng Android Studio (Ladybug 2024.2 trở lên, JDK 17).
2. Chờ Gradle sync (cần Internet lần đầu), Android Studio sẽ tự tải Gradle 8.9 theo `gradle/wrapper`.
3. Chọn máy ảo hoặc điện thoại (Android 8.0 / API 26 trở lên) rồi bấm Run.

## Cấu trúc
- `data/` Room: entity, DAO, database, định dạng/phân tích tiền (`Money.kt`)
- `MainViewModel.kt` trạng thái và thao tác dữ liệu
- `ui/screens/` màn hình chính, thêm/sửa giao dịch, danh mục
- `MainActivity.kt` điều hướng

## Build APK bằng GitHub Actions
1. Tạo repo trên GitHub, đẩy toàn bộ thư mục này lên nhánh `main`.
2. Vào tab **Actions** → workflow **Build APK** (tự chạy khi push, hoặc bấm **Run workflow**).
3. Khi xong (khoảng 3–6 phút), mở lần chạy đó → mục **Artifacts** → tải `SoChiTieu-debug-apk` (file zip chứa `app-debug.apk`).
4. Giải nén, chép APK vào điện thoại và cài (cho phép "cài từ nguồn không xác định").
5. Muốn có link tải cố định: tạo tag, ví dụ `git tag v1.0 && git push origin v1.0`, APK sẽ được gắn vào mục **Releases**.

APK này ký bằng khóa debug, đủ để cài dùng cá nhân; muốn đưa lên Google Play cần thêm bước ký release.

## Bước tiếp theo
Ngân sách theo danh mục, biểu đồ, nhiều ví, giao dịch định kỳ, nhắc nhở, sao lưu/xuất CSV.
