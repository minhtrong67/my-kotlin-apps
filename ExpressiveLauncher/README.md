# Expressive Launcher

Launcher Android (Kotlin + Jetpack Compose), phong cách Material 3 Expressive, lấy cảm hứng từ launcher Pixel.

## Chạy thử
1. Android Studio → **File > Open** → chọn thư mục này, đợi Gradle sync (Gradle JDK 21 OK, Distribution: Wrapper).
2. Chạy ▶ trên máy thật hoặc emulator (API 26+).
3. Bấm nút Home → chọn **Expressive Launcher** → **Always**
   (hoặc: Cài đặt > Ứng dụng > Ứng dụng mặc định > Ứng dụng màn hình chính).
4. Muốn quay lại launcher cũ: cùng chỗ đó chọn lại launcher gốc, hoặc gỡ app.

## Dùng
- Màn hình chính có nhiều trang (vuốt ngang). Nhấn giữ icon rồi kéo để sắp xếp; thả app lên app khác để tạo thư mục; kéo sát mép để sang trang.
- Kéo icon lên vùng **Remove** / **App info** xuất hiện ở đầu màn hình.
- Cài đặt (nhấn giữ vùng trống): Add widget, Hidden apps, icon themed, hình dạng icon, số cột, hình nền.
- Vuốt lên (hoặc chạm ô tìm kiếm) để mở danh sách app; kéo xuống để đóng.
- Nhấn giữ app: app shortcuts, thêm/bỏ/dời trong dock, thông tin app, gỡ cài đặt.
- Nhấn giữ vùng trống ở màn hình chính: cài đặt (icon themed, hình dạng icon, số cột, hình nền, launcher mặc định).

## Cấu trúc
- `LauncherViewModel.kt` – danh sách app (LauncherApps + callback hệ thống), dock, cài đặt
- `icons/` – hình dạng M3E (graphics-shapes), render + cache icon
- `ui/` – theme, màn hình chính, drawer, cài đặt, lớp bề rộng cửa sổ
- `DESIGN.md` – quyết định thiết kế, trạng thái, truy cập, tự chấm điểm

## Tối ưu tài nguyên/pin
Không service nền, không polling; cập nhật app bằng callback hệ thống; đồng hồ chỉ nghe TIME_TICK khi launcher hiển thị;
drawer chỉ được compose khi mở; icon render một lần và cache LruCache (tự thu nhỏ khi hệ thống thiếu bộ nhớ);
bản release bật R8 + shrink resources.

## Nếu sync/build lỗi
Dự án chưa được build thử trong môi trường tạo ra nó. Gửi log lỗi để chỉnh tiếp.
