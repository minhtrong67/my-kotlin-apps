# Expressive Launcher – Design handoff (skill `material-design-3-ui` v1.1.1, đã đọc đủ references)

## 1. Design intent
Tác vụ chính: **mở app nhanh** (dock → 1 chạm; drawer → vuốt lên hoặc tìm kiếm).
Phân cấp: giờ (thông tin) → dock (hành động chính) → ô tìm kiếm (hành động phụ). Hình nền là nền.

## 2. Layout & adaptive (theo cửa sổ, không theo loại thiết bị)
Lớp bề rộng theo ngưỡng chính thức (`WindowWidthClass.kt`): Compact < 600, Medium 600–839, Expanded ≥ 840dp — tính theo bề rộng cửa sổ hiện tại.

| Lớp | Home (tối đa) | Drawer |
|---|---|---|
| Compact | toàn bề rộng | lưới 4/5/6 cột (cài đặt) |
| Medium | 560dp, canh giữa | `Adaptive(96dp)`, tối đa 840dp |
| Expanded | 640dp, canh giữa | `Adaptive(96dp)`, tối đa 960dp |
Inset: system bars + display cutout; IME qua `imePadding()`; edge-to-edge. Query tìm kiếm và trạng thái sheet được giữ khi xoay/đổi kích thước.
Chưa làm: tránh bản lề màn hình gập, bố cục 2 vùng, đổi kích thước widget, kéo thả widget.

## 3. Theme roles
| Vai trò | Token |
|---|---|
| Glance / dock / search | `surfaceContainerHigh` (đặc → tương phản không phụ thuộc hình nền) |
| Drawer | `surfaceContainerLow` |
| Giờ (điểm nhấn duy nhất dùng `primary` ở diện lớn) | `primary`; ngày `onSurfaceVariant` |
| Icon themed | `primaryContainer` + `onPrimaryContainer` |
| Gỡ cài đặt | `error` (text + icon), tách bằng divider |
| Shape | 8 (menu) · 12 · 16 · 20 (focus ring, hàng cài đặt) · 28 (dock, glance, drawer, sheet) — gần thang mặc định M3 |
| Spacing | nhịp 4dp (4/8/12/16/20/24/28) |

Màu động (Android 12+) qua `dynamic*ColorScheme`. Fallback (Android < 12) hiện là baseline M3, tách thành `FallbackLightColors/FallbackDarkColors` trong `Theme.kt` để thay bằng bản xuất từ Material Theme Builder.

## 4. Component map
- Ô app: `combinedClickable` (Role.Button) + `DropdownMenu`. Dock: `Surface`. Tìm kiếm: `Surface(onClick)` → `BasicTextField`.
- Cài đặt: `ModalBottomSheet`; `Switch` (toggleable, hiệu lực ngay, không có nút Lưu); **SegmentedButton** cho số cột (thay FilterChip); nhóm chọn hình = radio tuỳ biến; hai nút phụ = `OutlinedButton` (không có nút filled cạnh tranh).
- Sắp xếp dock: menu nhấn giữ có "Move earlier/later in dock" (đồng thời là custom accessibility action) — thay cho kéo thả để dùng được bằng TalkBack/bàn phím.
- Phản hồi: `Snackbar` cho lỗi mở app; `CircularProgressIndicator` khi tải.

## 5. States
| | Xử lý |
|---|---|
| pressed | state layer 10% `onSurface` + scale 0.92 (spring nhẹ) |
| hover | state layer 8% |
| focus | viền `primary` 3dp |
| loading | spinner có tên truy cập "Loading apps" |
| empty | giải thích + nút **Clear search** |
| error | Snackbar + tự làm mới danh sách |
| disabled | "Dock is full (5 apps)" |
| selected | nền `primaryContainer` **+ dấu tích**; segmented button có dấu tích mặc định |

## 6. Accessibility
- Target ≥ 48dp. Icon dock có `contentDescription`; menu nhấn giữ có custom accessibility actions; ô tìm kiếm có tên truy cập.
- Focus nhìn thấy được; role Button / Switch / RadioButton đúng.
- Văn bản: nhãn 2 dòng khi font scale > 1.3; đồng hồ co giãn tối đa 130% và không xuống dòng.
- Đa ngôn ngữ: toàn bộ chuỗi trong `strings.xml` (en, vi); padding dùng start/end (RTL).
- Reduced motion: đọc `ANIMATOR_DURATION_SCALE`; = 0 thì drawer chuyển tức thì, bỏ scale; nghĩa trạng thái vẫn còn nhờ state layer.

## 7. Motion
- Nhấn ô app: spring nhẹ, nhanh (thao tác lặp lại nhiều).
- Drawer: bám theo ngón tay + spring settle (chuyển động không gian có chủ đích); home mờ và thu nhỏ 8% để thể hiện quan hệ trên/dưới.
- Không có animation trang trí khác.

## 8. Expressive restraint
Expressive (3 đòn bẩy): **shape** (icon cookie/burst), **size/typography** (đồng hồ lớn đậm), **motion** (spring drawer). Calm: lưới drawer, cài đặt, menu.
API: dùng API ổn định (BOM 2024.12.01 → material3 1.3.1); không dùng API expressive chưa xác minh stable. Nâng M3 1.4+ cần nâng compileSdk/AGP.

## 9. Self-audit (chưa chạy trên thiết bị)
| Mục | Điểm | Ghi chú |
|---|---|---|
| Task clarity | 2 | |
| Information hierarchy | 2 | |
| Component semantics | 2 | segmented button, switch tức thì, destructive tách riêng |
| Token discipline | 2 | không còn màu literal trong màn hình (trừ nền icon app) |
| Adaptive behavior | 1 | chưa xử lý hinge/2 vùng, chưa test đúng ranh giới 600/840dp |
| States & feedback | 2 | |
| Accessibility | 1 | chưa test TalkBack, font scale 200%, contrast trên mọi hình nền |
| Expressive restraint | 2 | |
Home có 3 container (glance/dock/search): mỗi cái một chức năng và cần nền đặc để đọc trên mọi hình nền.

## 10. Màn hình chính nâng cao (kéo thả, trang, thư mục, widget, ẩn app)
- **Lưới:** 4 cột × 5 hàng mỗi trang, nhiều trang (HorizontalPager) + chấm báo trang. Trang trống tự bị loại.
- **Kéo thả:** nhấn giữ icon/thư mục rồi kéo; nhả đứng yên = mở menu. Thả lên vùng "Remove" / "App info" ở trên cùng; thả vào dock để ghim; thả vào ô trống để di chuyển; kéo sát mép giữ 0,7 giây để sang trang (mép phải trang cuối tạo trang mới).
- **Thư mục:** thả app lên app khác để tạo thư mục, thả lên thư mục để thêm. Mở = hộp thoại có đổi tên; thư mục < 2 app tự giải thể. Khung thư mục dùng đúng hình dạng icon đang chọn.
- **Widget:** chọn từ danh sách (có xem trước), nhấn giữ widget → Remove. Host chỉ lắng nghe khi launcher hiển thị.
- **Ẩn app:** menu nhấn giữ → Hide app; mở lại trong Cài đặt → Hidden apps. App ẩn bị loại khỏi drawer, tìm kiếm, home và dock.
- **Lối thay thế cho kéo thả (truy cập):** menu + custom accessibility actions: Add to home, Remove from home, Add/Remove dock, Move earlier/later, Remove from folder.
- **Khoảng trống truy cập đã biết:** tạo thư mục hiện chỉ bằng kéo thả.
- **Chưa làm:** kéo thả widget, đổi kích thước widget, widget trong dock, ghim shortcut.
