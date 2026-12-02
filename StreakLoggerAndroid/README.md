# Streak Logger cho Android

Bản Android native (Kotlin + Jetpack Compose + **Material 3 Expressive**) của web app React/Firebase **Streak Logger**.
Dùng chung tài khoản Google và cùng dữ liệu Firestore với bản web, nên hai nền tảng đồng bộ realtime với nhau.

![Icon](docs/app-icon-preview.png)

## Chạy được trong 5 bước

Cần Android Studio mới nhất (hỗ trợ AGP 9.5, JDK 17+).

1. Mở thư mục này bằng Android Studio, chờ Gradle sync.
2. Vào [Firebase Console](https://console.firebase.google.com) > dự án của bạn > **Add app > Android**.
   - Package name: `com.minhtrong67.streaklogger`
   - SHA-1: chạy `./gradlew signingReport` (dòng `Variant: debug`) rồi dán vào. Khi phát hành bản release, thêm cả SHA-1 của keystore release.
3. Bật **Authentication > Sign-in method > Google** (nếu bản web đã dùng thì đã bật sẵn).
4. Cấu hình khóa: đặt `google-services.json` vào `app/`, hoặc điền `.env` (mẫu `.env.example`) và Gradle tự sinh file đó. Cả hai đã nằm trong `.gitignore`, đừng commit.
   File chỉ có `oauth_client` loại web sau khi bạn đã thêm SHA-1 và bật Google sign-in; nếu thiếu, tải lại file sau khi làm bước 2 và 3.
5. Bấm Run. Firestore Rules **giữ nguyên** như bản web (bản sao ở `firebase/firestore.rules`), không cần deploy lại.

## Tính năng (tương đương bản web)

| Màn hình | Có gì |
|---|---|
| Đăng nhập | Google qua Credential Manager (hộp chọn tài khoản của hệ thống) |
| Chung | Vuốt ngang để chuyển giữa 4 màn hình, nút lên đầu trang ở danh sách dài |
| Mốc thời gian | Số ngày lớn + năm/tháng/ngày/giờ/phút + giây nhảy realtime, đếm ngược nếu mốc ở tương lai, sao chép, sửa (có xác nhận), đặt lại |
| Nhật ký | Nhóm theo ngày, tìm kiếm, lọc theo buổi và khoảng ngày, 4 kiểu sắp xếp, vuốt phải để sửa, vuốt trái để xóa, chạm để xem chi tiết |
| Thống kê | Chọn năm, 4 chỉ số, 2 biểu đồ vành khuyên chạm được (theo tháng, theo buổi) |
| Cài đặt | Sáng/Tối/Hệ thống, 19 màu chủ đề giống web + Material You (Android 12+), cỡ chữ (dùng font hệ thống), ngôn ngữ Việt/Anh, nhập CSV/JSON, xuất CSV/JSON, khôi phục mặc định |

Khác biệt có chủ đích so với web, do đặc thù di động:

- **Ngoại tuyến thật sự**: Firestore lưu đệm cục bộ; ghi lạc quan, giao diện cập nhật ngay và tự đồng bộ khi có mạng (banner báo ngoại tuyến ở đáy).
- **Không phân trang**: danh sách cuộn vô hạn, nhóm theo ngày.
- **Chưa port**: xuất Excel/Word/PDF/PNG và nhập `.xlsx`. Nhập/xuất CSV và JSON hoạt động, định dạng giống bản web (CSV nhận cả tiêu đề tiếng Việt lẫn tiếng Anh, tự nhận dấu `,` `;` hoặc tab; dòng trùng ngày + giờ + thời lượng sẽ ghi đè).

## Material 3 Expressive đã áp dụng

| Nhóm | Áp dụng trong app |
|---|---|
| Theme | `MaterialExpressiveTheme` + `MotionScheme.expressive()` (chuyển động lò xo cho mọi component), bo góc lớn |
| Chữ | Token nhấn mạnh `titleLargeEmphasized`, `headlineMediumEmphasized`, `displayLargeEmphasized`... cho tiêu đề và số lớn |
| Hình khối | `MaterialShapes.Cookie12Sided/9Sided` (avatar, trạng thái trống, hero), nút và icon button biến hình khi nhấn (`shapes = ButtonDefaults.shapes()`), ô màu biến hình khi chọn |
| Nút | `ToggleButton` kết nối (`ButtonGroupDefaults.connected*ButtonShapes`) cho chế độ sáng/tối, cỡ chữ, ngôn ngữ |
| Điều hướng | `ShortNavigationBar` + vuốt ngang chuyển trang bằng `HorizontalPager` |
| Danh sách | Thẻ nhật ký kiểu segmented list (đầu và cuối nhóm bo lớn, giữa bo nhỏ) |
| Tiến trình | `LoadingIndicator` biến hình khi đăng nhập/khởi động, `LinearWavyProgressIndicator` khi nhập dữ liệu |

Màu: app giữ bảng màu sinh từ cùng seed với web (19 màu + Material You) thay vì `expressiveLightColorScheme()`, vì hàm đó chỉ có bản sáng và sẽ làm mất sự khớp màu với web.

## Cấu trúc

```
app/src/main/java/com/minhtrong67/streaklogger/
  core/   Logic thuần Kotlin (ngày giờ, validation, thống kê, lọc, CSV, import). Có unit test.
  data/   Firebase Auth, Firestore, DataStore cài đặt, nhập/xuất tệp, kết nối mạng
  ui/     Theme (M3 Expressive), components, 5 màn hình, ViewModel
scripts/  Sinh tự động: bảng màu, chuỗi song ngữ, icon Lucide, app icon
```

Dữ liệu Firestore (không đổi so với web):
`users/{uid}/streakPosts/{id}` (duration, post_date, post_time, description) và `users/{uid}/timeStreaks/current` (title, start_at ISO, note).

### Nguồn sinh tự động (để Android luôn khớp web)

- `SeedSchemes.kt`: bảng màu sinh từ **cùng thư viện `@material/material-color-utilities` và cùng seed** với web, nên từng mã hex khớp.
- `strings.xml` (en/vi): sinh từ `src/i18n` của web. Sửa i18n rồi chạy lại `scripts/gen-strings.mjs`.
- `ic_*.xml`: icon Lucide (cùng bộ với web) đổi sang VectorDrawable.
- App icon: cookie 12 cánh + ngọn lửa, hình học giống logo web. Có lớp **themed icon** cho Android 13+ và ảnh Play Store 512px (`app/ic_launcher-playstore.png`).

Chạy lại bộ sinh: `cd scripts && npm i`, copy `src/i18n/{en,vi}.js` thành `i18n/{en,vi}.mjs`, rồi `npx esbuild gen-schemes.mjs --bundle --platform=node --format=esm --outfile=g.mjs && node g.mjs` (tương tự cho các script còn lại).

> Lưu ý: app dùng API Material 3 Expressive nên `material3` được ghim ở `1.5.0-rc01` trong `gradle/libs.versions.toml`. Khi bản 1.5.0 ổn định ra mắt, chỉ cần đổi số phiên bản này.

## Kiểm thử

Logic lõi có 33 unit test (`app/src/test`), chạy bằng `./gradlew test`.

## Build APK cài được

`./gradlew assembleRelease` cho ra `app/build/outputs/apk/release/app-release.apk` **đã ký**:
- Chưa có `keystore.properties`: ký bằng debug keystore, cài thẳng lên điện thoại để dùng thử (SHA-1 debug phải có trong Firebase).
- Có `keystore.properties` (mẫu: `keystore.properties.example`): ký bằng keystore riêng của bạn. Nhớ thêm SHA-1 của keystore đó vào Firebase rồi tải lại `google-services.json`.

## Phát hành

Tạo keystore, thêm SHA-1 release vào Firebase, rồi `./gradlew bundleRelease`. R8 và rút gọn tài nguyên đã bật sẵn.
