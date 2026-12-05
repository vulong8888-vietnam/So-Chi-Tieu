# Sổ chi tiêu

Ứng dụng ghi chi tiêu hằng ngày cho Android. Kotlin, Jetpack Compose, Room. Dữ liệu lưu offline trên máy.

## Tính năng (bản đầu)
- Thêm, sửa, xóa khoản chi/thu; chọn danh mục, ngày, ghi chú
- Nhập tiền nhanh: gõ `50k`, `1.5tr`, `2m`, hoặc dùng nút `000` / `k` / `tr`
- Danh mục có biểu tượng và màu, tự thêm/sửa/xóa (không xóa được nếu đã có giao dịch)
- Danh sách theo ngày, chuyển tháng, tổng thu / chi / số dư
- **Tìm kiếm và lọc** (biểu tượng kính lúp ở màn chính): tìm theo ghi chú, tên danh mục hoặc số tiền (gõ `50k`), gõ không dấu vẫn ra ("an uong" → "Ăn uống"); lọc theo loại thu/chi, nhiều danh mục, khoảng ngày (tháng này, 30 ngày, năm nay hoặc tự chọn), khoảng số tiền; hiện tổng thu/chi của kết quả, bấm vào giao dịch để sửa
- **Tổng kết tháng**: còn lại, tỷ lệ tiết kiệm, chi trung bình/ngày, ngày chi nhiều nhất, so sánh với tháng trước, biểu đồ chi theo ngày, chi/thu theo danh mục
- **Tổng kết năm**: tổng thu/chi/còn lại, chi trung bình/tháng, tháng chi nhiều/ít nhất, biểu đồ thu chi 12 tháng, chi tiết từng tháng (bấm để xem tháng đó), chi/thu theo danh mục
- **Ngân sách**: đặt hạn mức chi cả tháng và cho từng danh mục, thanh tiến độ (xanh → cam từ 80% → đỏ khi vượt), màn hình chính hiện cảnh báo khi một mục dùng từ 80% hạn mức (menu ⋮ → Ngân sách)
- **Chi tiêu định kỳ** (menu ⋮): tiền nhà, internet, lương... lặp hằng ngày/tuần/tháng/năm, app tự ghi giao dịch khi đến ngày (tháng ngắn thì lùi về ngày cuối tháng), bật/tạm dừng từng khoản
- **Nhắc nhở hằng ngày** (menu ⋮ → Cài đặt): thông báo "Hôm nay bạn đã ghi chi tiêu chưa?" vào giờ bạn chọn, chỉ nhắc khi hôm nay chưa có giao dịch nào
- **Sao lưu / khôi phục** file JSON và **xuất CSV** mở bằng Excel (menu ⋮ → Cài đặt); chọn nơi lưu bằng bộ chọn file của Android (bộ nhớ máy, Google Drive...)
- **Nhiều ví** (menu ⋮ → Ví): tiền mặt, ngân hàng, ví điện tử... mỗi ví có số dư ban đầu, biểu tượng, màu; mỗi giao dịch và khoản định kỳ thuộc một ví; chuyển tiền giữa các ví (không tính vào thu/chi); màn chính hiện số dư từng ví; tìm kiếm lọc theo ví; CSV có cột Ví; sao lưu JSON gồm cả ví (file sao lưu cũ vẫn khôi phục được). Giao dịch cũ tự vào ví "Tiền mặt"
- **Đồng bộ Google Drive** (menu ⋮ → Đồng bộ Google Drive): nhiều điện thoại dùng chung dữ liệu, tự gộp (không mất giao dịch), lưu trong thư mục ẩn của app trên Drive; cần cấu hình OAuth một lần (xem bên dưới)
- **Đồng bộ Google Drive** (menu ⋮ → Đồng bộ Google Drive): nhiều điện thoại cùng nhập chi tiêu, app tự gộp vào một bản chung trong thư mục ẩn của app trên Drive của bạn (không lẫn file khác). Giao dịch các máy cộng dồn, cùng sửa một khoản thì lấy bản sửa sau, xóa ở máy này thì xóa ở máy khác, danh mục/ví trùng tên được gộp. Tự đồng bộ khi mở app và vài giây sau mỗi thay đổi. Cần tạo OAuth client một lần: xem `HUONG_DAN_GOOGLE_DRIVE.md`
- Giao diện gọn, hiện đại: nền sáng/tối dịu, thẻ bo tròn, số dư lớn ở đầu màn hình, giao dịch gom theo ngày; mọi mục phụ nằm trong menu ⋮
- **Nhiều phong cách giao diện** (menu ⋮ → Giao diện): 7 bảng màu (Xanh ngọc, Đại dương, Tím mộng mơ, Hồng đào, Cam nắng, Than chì, Giấy cũ), chế độ Theo hệ thống/Sáng/Tối, tùy chọn nền đen thật cho màn OLED; đổi là áp dụng ngay và được nhớ
- Icon ứng dụng thích ứng (adaptive icon) hình chiếc ví có tờ tiền nhô ra, có hỗ trợ icon đơn sắc theo chủ đề của Android 13+
- Giao diện sáng/tối theo hệ thống, tiền VND không số thập phân

## Cách chạy
1. Mở thư mục này bằng Android Studio (Ladybug 2024.2 trở lên, JDK 17).
2. Chờ Gradle sync (cần Internet lần đầu), Android Studio sẽ tự tải Gradle 8.9 theo `gradle/wrapper`.
3. Chọn máy ảo hoặc điện thoại (Android 8.0 / API 26 trở lên) rồi bấm Run.

## Cấu trúc
- `data/` Room: entity, DAO, database, định dạng/phân tích tiền (`Money.kt`)
- `MainViewModel.kt` trạng thái và thao tác dữ liệu
- `data/Summary.kt` tổng kết tháng/năm; `data/Search.kt` tìm kiếm và lọc; `data/Budget.kt` tình trạng ngân sách; `data/Recurring.kt` lịch và tự tạo giao dịch định kỳ; `data/Wallet.kt` số dư ví; `data/Sync.kt` + `data/SyncStore.kt` + `sync/` đồng bộ Google Drive; `data/Sync.kt` gộp dữ liệu giữa các máy; `sync/` kết nối Google Drive; `data/Backup.kt` sao lưu JSON và CSV
- `reminder/Reminder.kt` nhắc nhở hằng ngày (WorkManager + thông báo)
- `ui/screens/` màn hình chính, thêm/sửa giao dịch, danh mục, tổng kết
- `MainActivity.kt` điều hướng

## Build APK bằng GitHub Actions
1. Tạo repo trên GitHub, đẩy toàn bộ thư mục này lên nhánh `main`.
2. Vào tab **Actions** → workflow **Build APK** (tự chạy khi push, hoặc bấm **Run workflow**).
3. Khi xong (khoảng 3–6 phút), mở lần chạy đó → mục **Artifacts** → tải `SoChiTieu-debug-apk` (file zip chứa `app-debug.apk`).
4. Giải nén, chép APK vào điện thoại và cài (cho phép "cài từ nguồn không xác định").
5. Muốn có link tải cố định: tạo tag, ví dụ `git tag v1.0 && git push origin v1.0`, APK sẽ được gắn vào mục **Releases**.

Mỗi lần build trên GitHub, số phiên bản (versionCode) tự tăng theo số lần chạy, nên khi cài đè Android hiện nút **Cập nhật** và giữ nguyên dữ liệu.

APK này ký bằng khóa debug cố định `app/debug.keystore` (đã nằm trong repo), nên các bản build sau đều cài đè lên bản cũ được mà không mất dữ liệu. Lần đầu chuyển sang khóa này cần gỡ bản cũ một lần (hãy xuất CSV hoặc ghi lại dữ liệu quan trọng trước). Khóa debug đủ để cài dùng cá nhân; muốn đưa lên Google Play cần thêm bước ký release bằng khóa riêng.

## Cấu hình đồng bộ Google Drive (làm một lần)
1. Vào https://console.cloud.google.com, tạo dự án mới (ví dụ "So chi tieu").
2. **APIs & Services → Library** → tìm **Google Drive API** → **Enable**.
3. **APIs & Services → OAuth consent screen** (Google Auth platform → Branding): chọn **External**, điền tên app và email; ở mục Audience bấm **Publish app** (đưa lên "In production"). Scope dùng là `drive.appdata`, không cần Google xét duyệt. Nếu để chế độ Testing thì phải thêm email của bạn vào Test users và đăng nhập sẽ hết hạn sau 7 ngày.
4. **Credentials → Create credentials → OAuth client ID** → loại **Android**:
   - Package name: `vn.sochitieu`
   - SHA-1: `07:99:E7:1D:6B:84:31:4F:27:C3:DA:32:DC:98:C6:67:0C:8B:E5:DF` (của `app/debug.keystore`; mọi bản build GitHub đều dùng khóa này)
5. Không cần chép mã nào vào code. Cài app, vào menu ⋮ → Đồng bộ Google Drive → Đăng nhập. Trên máy thứ hai làm tương tự với cùng tài khoản Google.
Lỗi "Cấu hình OAuth chưa khớp" nghĩa là tên gói hoặc SHA-1 ở bước 4 chưa đúng; có thể mất vài phút để Google áp dụng.

## Bước tiếp theo
Khóa app bằng vân tay/PIN, widget thêm chi nhanh.
