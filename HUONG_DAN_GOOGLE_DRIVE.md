# Cài đặt đồng bộ Google Drive (làm một lần, khoảng 10 phút)

App lưu dữ liệu chung trong thư mục ẩn của chính app trên Google Drive của bạn. Để Google cho phép, bạn cần tạo một "OAuth client" miễn phí cho app. Không có khóa bí mật nào phải dán vào code.

Thông tin cần dùng:
- Tên gói (package name): `vn.sochitieu`
- Mã SHA-1 của khóa ký (khóa `app/debug.keystore` trong repo): `07:99:E7:1D:6B:84:31:4F:27:C3:DA:32:DC:98:C6:67:0C:8B:E5:DF`

## Các bước
1. Vào https://console.cloud.google.com, đăng nhập bằng tài khoản Google bạn muốn dùng, bấm **Select a project → New project**, đặt tên (ví dụ "So chi tieu") rồi **Create**.
2. Menu **APIs & Services → Library**, tìm **Google Drive API**, bấm **Enable**.
3. Menu **APIs & Services → OAuth consent screen** (hoặc **Google Auth Platform**):
   - User type: **External**, điền tên app và email của bạn.
   - Ở phần **Scopes / Data access**, thêm scope `.../auth/drive.appdata` ("See, create, and delete its own configuration data in your Google Drive").
   - Ở **Audience**, bấm **Publish app** (chuyển sang In production). Scope này không cần Google duyệt. Nếu để chế độ Testing, bạn phải thêm email của mình vào Test users và đăng nhập sẽ bị hết hạn sau 7 ngày.
4. Menu **APIs & Services → Credentials → Create credentials → OAuth client ID**:
   - Application type: **Android**
   - Package name: `vn.sochitieu`
   - SHA-1 certificate fingerprint: dán mã SHA-1 ở trên
   - Bấm **Create**. Không cần chép Client ID đi đâu.
5. Cài APK mới lên các máy, mở app → menu ⋮ → **Đồng bộ Google Drive** → **Đăng nhập Google và bật đồng bộ**, chọn cùng một tài khoản Google trên mọi máy.

## Lỗi thường gặp
- "Cấu hình OAuth chưa khớp": sai tên gói hoặc SHA-1 ở bước 4. Mã SHA-1 chỉ đúng khi bản APK được ký bằng `app/debug.keystore` (đã có sẵn trong repo, đừng xóa).
- "Chưa bật Google Drive API": làm lại bước 2 đúng dự án đã tạo OAuth client; sau khi bật chờ vài phút.
- Vẫn không được: gửi mình dòng thông báo lỗi hiện ở màn hình Đồng bộ.
