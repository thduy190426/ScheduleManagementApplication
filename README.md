# ScheduleManager

**ScheduleManager** là một ứng dụng quản lý lịch trình và công việc mạnh mẽ, hiện đại dành cho Android. Ứng dụng giúp người dùng tối ưu hóa thời gian, theo dõi các tác vụ hàng ngày và cải thiện năng suất thông qua giao diện trực quan và các tính năng quản lý thông minh.

## Các tính năng nổi bật

### 1. Quản lý lịch trình thông minh
- **CRUD Công việc:** Thêm, sửa, xóa và xem chi tiết các lịch trình một cách dễ dàng.
- **Phân loại & Ưu tiên:** Sắp xếp công việc theo danh mục (Công việc, Cá nhân, Học tập, Sức khỏe...) và mức độ ưu tiên (Cao, Trung bình, Thấp).
- **Lịch lặp lại:** Hỗ trợ lặp lại hàng ngày, hàng tuần, hàng tháng hoặc tùy chỉnh theo nhu cầu.
- **Tác vụ con (Sub-tasks):** Chia nhỏ công việc lớn thành các bước nhỏ hơn để dễ dàng thực hiện.
- **Đính kèm hình ảnh:** Thêm hình ảnh minh họa cho các ghi chú hoặc công việc.

### 2. Giao diện & Trải nghiệm người dùng
- **Chế độ xem đa dạng:** Theo dõi công việc qua các Tab (Hôm nay, Tuần này, Tất cả) hoặc giao diện Lịch (Calendar View).
- **Chế độ tối (Dark Mode):** Bảo vệ mắt và tiết kiệm pin.
- **Đa ngôn ngữ:** Hỗ trợ đầy đủ tiếng Việt và tiếng Anh.
- **Widget tiện lợi:** Xem nhanh lịch trình ngay trên màn hình chính của điện thoại.
- **Onboarding:** Hướng dẫn người dùng mới làm quen với ứng dụng một cách nhanh chóng.

### 3. Năng suất & Phân tích
- **Chế độ Tập trung (Focus Mode):** Tích hợp đồng hồ Pomodoro giúp bạn tập trung sâu vào công việc.
- **Thống kê (Statistics):** Biểu đồ trực quan về tỉ lệ hoàn thành công việc và xu hướng tập trung theo tuần.
- **Tìm kiếm nâng cao:** Tìm kiếm nhanh chóng bằng từ khóa hoặc bộ lọc thông minh (ví dụ: `p:high` để tìm việc ưu tiên cao).

### 4. An toàn & Bảo mật
- **Khóa PIN (Pin Lock):** Bảo vệ dữ liệu cá nhân của bạn khỏi những truy cập không mong muốn.
- **Thùng rác (Trash):** Khôi phục các lịch trình đã xóa trong vòng 7 ngày trước khi bị xóa vĩnh viễn.

### 5. Quản lý dữ liệu
- **Sao lưu & Khôi phục:** Xuất/Nhập dữ liệu qua file JSON để tránh mất mát thông tin.
- **Xuất báo cáo:** Hỗ trợ xuất danh sách công việc ra định dạng **CSV (Excel)** hoặc **PDF** để in ấn hoặc lưu trữ.

---

## Công nghệ sử dụng

Dự án được phát triển bằng ngôn ngữ **Java** với các công nghệ và thư viện hàng đầu:

- **Kiến trúc:** Mô hình MVC/MVP kết hợp với ContentProvider để quản lý dữ liệu.
- **Database:** SQLite (lưu trữ cục bộ an toàn và nhanh chóng).
- **UI/UX:**
  - Material Design 3 (Material Components).
  - ViewPager2 & TabLayout cho điều hướng mượt mà.
  - Fragments & CoordinatorLayout.
- **Thư viện bên thứ ba:**
  - `Glide`: Tải và hiển thị hình ảnh hiệu quả.
  - `MPAndroidChart`: Vẽ biểu đồ thống kê chuyên nghiệp.
  - `Material CalendarView`: Hiển thị lịch trình trực quan.
  - `ThreeTenABP`: Quản lý thời gian hiện đại.
  - `Gson`: Xử lý dữ liệu định dạng JSON.

---

## Hình ảnh minh họa
*(Cần bổ sung hình ảnh thực tế từ ứng dụng)*
- Màn hình chính (Today/Weekly/All)
- Chế độ Lịch
- Biểu đồ thống kê
- Cài đặt & Khóa PIN

---

## ⚙Cài đặt & Sử dụng

### Yêu cầu hệ thống
- Android SDK 26 (Android 8.0) trở lên.
- Android Studio Ladybug hoặc phiên bản mới hơn.

### Các bước thực hiện
1. **Clone project:**
   ```bash
   git clone https://github.com/[username]/ScheduleManagementApplication.git
   ```
2. **Mở dự án:** Mở thư mục dự án bằng Android Studio.
3. **Sync Gradle:** Chờ Android Studio tải các dependencies và đồng bộ dự án.
4. **Chạy ứng dụng:** Kết nối thiết bị Android hoặc Emulator và nhấn **Run**.

---

## Cấu trúc thư mục chính

```text
app/src/main/
├── java/com/example/schedulemanager/
│   ├── activities/      # Các màn hình chính của ứng dụng
│   ├── fragments/       # Các thành phần giao diện nhỏ trong Tab
│   ├── database/        # DatabaseHelper, Contract và Provider
│   ├── models/          # Các đối tượng dữ liệu (Schedule, Category,...)
│   ├── adapters/        # Bộ nạp dữ liệu cho RecyclerView
│   ├── services/        # Xử lý các tác vụ nền
│   ├── receivers/       # Nhận thông báo hệ thống và nhắc nhở
│   └── widgets/         # Xử lý Widget trên màn hình chính
└── res/
    ├── layout/          # Giao diện XML
    ├── menu/            # Menu điều hướng và toolbar
    └── values/          # Strings, Colors, Themes (Hỗ trợ đa ngôn ngữ)
```

---

## Đóng góp
Nếu bạn có bất kỳ đóng góp nào để cải thiện ứng dụng, vui lòng tạo **Issue** hoặc gửi **Pull Request**. Mọi đóng góp đều được trân trọng!

## Giấy phép
Dự án được phát hành dưới giấy phép [MIT License](LICENSE).

---
*Developed by [TranHoangDuy - VirusBetaTester]*
