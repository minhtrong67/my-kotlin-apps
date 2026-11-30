# Wifi Vault — Android (Kotlin · Jetpack Compose · Material 3 Expressive · Firebase)

Bản Android native của web app **Wifi Vault** (React + Firebase). Dùng **chung dự án Firebase, đăng nhập Google và dữ liệu Firestore**
(`users/{uid}/wifis`, `users/{uid}/categories`) nên web và Android đồng bộ realtime với nhau.

## Cài đặt (làm một lần)

1. **Cấu hình Firebase nằm trong `.env`** (thư mục gốc, đã nằm trong `.gitignore`). Sao chép `.env.example` thành `.env` và điền giá trị
   từ Firebase Console → *Project settings → Your apps → Android* (package `com.minhtrong67.wifivault`).
   Gradle đọc `.env` lúc build rồi đưa vào `BuildConfig`; app khởi tạo Firebase bằng code (`WifiVaultApplication`),
   nên **không cần `google-services.json`** và plugin google-services đã được bỏ. Trên CI, đặt cùng tên biến môi trường thay cho `.env`.
2. **Đăng ký SHA-1** (bắt buộc cho Google Sign-In): chạy `./gradlew signingReport`, copy SHA-1 của biến thể `debug` vào
   *Project settings → Your apps → Android → Add fingerprint* (khi phát hành, thêm cả SHA-1 của keystore release / Play App Signing).
3. *Authentication → Sign-in method*: đảm bảo **Google** đã bật (web đang dùng sẵn).
4. *Firestore → Rules*: giữ nguyên rules của bản web (xem `firestore.rules`).
5. Mở thư mục bằng **Android Studio** (bản mới nhất), *Sync* rồi *Run*.

> Lần đầu mở, nếu thiếu `gradle-wrapper.jar`, Android Studio sẽ tự xử lý; hoặc chạy `gradle wrapper --gradle-version 8.13`.

### Build bản release đã ký (`app-release.apk`)

Chạy `./gradlew assembleRelease` → file nằm ở `app/build/outputs/apk/release/app-release.apk` (đã ký, cài thẳng được).
- **Mặc định** (không khai báo gì): ký bằng **debug keystore** (`~/.android/debug.keystore`), nên SHA-1 chính là SHA-1 `debug` từ
  `./gradlew signingReport`. Nếu bạn đã thêm SHA-1 này vào Firebase thì Google Sign-In chạy ngay. Phù hợp để dùng cá nhân.
- **Keystore riêng** (khuyên dùng khi phát hành): tạo keystore, điền `KEYSTORE_FILE`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` trong `.env`,
  rồi thêm SHA-1 của keystore đó vào Firebase:
  ```
  keytool -genkeypair -v -keystore wifivault-release.jks -alias wifivault -keyalg RSA -keysize 2048 -validity 10000
  keytool -list -v -keystore wifivault-release.jks -alias wifivault   # xem SHA-1
  ```
  Nếu phát hành lên Google Play với Play App Signing, thêm cả SHA-1 *App signing key* trong Play Console.

### Về bảo mật
`.env` giúp khoá/ID không bị đẩy lên Git, nhưng các giá trị này vẫn nằm trong APK khi build (Firebase API key vốn không phải bí mật tuyệt đối).
Bảo vệ thật sự đến từ: **Firestore rules** theo từng user (đã có), **giới hạn API key** theo package + SHA-1 trong Google Cloud Console
(*APIs & Services → Credentials*), và có thể bật **Firebase App Check**.

## Tính năng (tương đương bản web)

| Màn hình | Nội dung |
|---|---|
| Đăng nhập | Google qua Credential Manager, hình trang trí Expressive chuyển động chậm |
| Trang chủ | Lời chào, thẻ số liệu (đếm lên), 5 wifi thêm gần đây |
| Wifi | Tìm kiếm, lọc theo danh mục, 5 kiểu sắp xếp, thêm/sửa (bottom sheet), xoá, hiện/ẩn & sao chép mật khẩu, vuốt phải = sửa, vuốt trái = xoá |
| Danh mục | Thêm, đổi tên (cập nhật cả wifi liên quan), xoá (chặn nếu còn wifi), tìm kiếm |
| Thống kê | 4 thẻ số liệu, biểu đồ vòng theo danh mục, xuất báo cáo **PDF / PNG** |
| Cài đặt | Sáng/tối/hệ thống, 12 màu chủ đề + **Dynamic Color** (Android 12+), cỡ chữ, ngôn ngữ (Tự động/VI/EN), trang mặc định, xuất/nhập **CSV · XLSX · JSON**, khôi phục mặc định, đăng xuất, ghi công |

Chi tiết giữ nguyên từ web: ràng buộc dữ liệu (tên ≤ 32, mật khẩu 8–63, ghi chú ≤ 200, danh mục ≤ 30), ID document theo hash tên
(`wifiId`) nên nhập lại cùng tên sẽ **ghi đè thay vì tạo bản sao**, màu theo danh mục, xác nhận trước khi nhập.

## Khác biệt có chủ đích so với web

- Ghi dữ liệu **không chờ máy chủ** (Firestore ghi cache cục bộ trước) → giao diện phản hồi tức thì, dùng được cả khi mất mạng.
- Mật khẩu được sao chép kèm cờ *sensitive* (Android 13+ không hiện nội dung trong bản xem trước clipboard).
- `allowBackup=false` để mật khẩu không bị sao lưu ra ngoài.
- Sửa wifi không còn hộp thoại xác nhận (đã có form kiểm tra dữ liệu) để thao tác nhanh hơn; xoá vẫn có xác nhận.
- Chưa có chọn font (web dùng Google Fonts); Android dùng font hệ thống.

## Cấu trúc

```
app/src/main/java/com/minhtrong67/wifivault/
├─ MainActivity.kt, AppViewModel.kt
├─ data/   Models · Validation (wifiId…) · VaultRepository (Firestore) · AuthRepository · SettingsRepository (DataStore)
│          FileIO (CSV/JSON/XLSX) · ReportExporter (PDF/PNG)
├─ ui/     AppRoot (điều hướng) · theme/ (M3 Expressive) · components/ · screens/
└─ util/   Contracts (SAF, clipboard)
store/     ic_launcher-playstore.png (512px) · icon-preview.png
```

## Ghi chú về Material 3 Expressive

Các API Expressive chính thức (`MaterialExpressiveTheme`, `MotionScheme.expressive()`, `MaterialShapes`) chỉ công khai ở bản Material3 **1.5.0-alpha**;
bản ổn định (1.4.x) để chúng ở dạng `internal`. Để build ổn định, project dùng Material3 ổn định và tự tái tạo phong cách Expressive:
bảng màu `PaletteStyle.Expressive` (MaterialKolor), hình cookie/sunny dựng bằng `graphics-shapes` (cùng công thức với `MaterialShapes`),
góc bo lớn, typography đậm và chuyển động lò xo. Khi Material3 phát hành bản ổn định có API Expressive, có thể thay `PolygonShape`
bằng `MaterialShapes.Cookie9Sided.toShape()` và `MaterialTheme` bằng `MaterialExpressiveTheme`.

## Icon

Adaptive icon theo phong cách Material 3 Expressive: cookie 9 cạnh bo mềm + sóng wifi + ổ khoá, nền tonal có blob "sunny".
Có lớp **monochrome** cho themed icons (Android 13+). File: `res/drawable/ic_launcher_*.xml`, `res/mipmap-anydpi-v26/`.
