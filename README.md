# ScheduleManager

**ScheduleManager** là một ứng dụng quản lý lịch trình và công việc hiện đại dành cho Android. Ứng dụng giúp người dùng tối ưu hóa thời gian, theo dõi các tác vụ hằng ngày và nâng cao năng suất thông qua giao diện trực quan cùng các tính năng quản lý thông minh.

---

## Các tính năng nổi bật

### 1. Quản lý lịch trình thông minh

- **CRUD công việc:** Thêm, sửa, xóa và xem chi tiết lịch trình một cách dễ dàng.
- **Phân loại và ưu tiên:** Sắp xếp công việc theo danh mục như Công việc, Cá nhân, Học tập, Sức khỏe và theo mức độ ưu tiên Cao, Trung bình, Thấp.
- **Lịch lặp lại:** Hỗ trợ thiết lập công việc lặp lại hằng ngày, hằng tuần, hằng tháng hoặc tùy chỉnh.
- **Tác vụ con:** Chia nhỏ công việc lớn thành nhiều bước nhỏ để dễ dàng quản lý và hoàn thành.
- **Đính kèm hình ảnh:** Thêm hình ảnh minh họa vào ghi chú hoặc lịch trình.

### 2. Giao diện và trải nghiệm người dùng

- **Chế độ xem đa dạng:** Theo dõi công việc theo các tab Hôm nay, Tuần này, Tất cả hoặc thông qua giao diện lịch.
- **Chế độ tối:** Hỗ trợ Dark Mode giúp giảm mỏi mắt và tiết kiệm pin.
- **Đa ngôn ngữ:** Hỗ trợ tiếng Việt và tiếng Anh.
- **Widget tiện lợi:** Xem nhanh các lịch trình quan trọng ngay trên màn hình chính.
- **Onboarding:** Hướng dẫn người dùng mới làm quen với ứng dụng nhanh chóng.

### 3. Năng suất và phân tích

- **Chế độ tập trung:** Tích hợp đồng hồ Pomodoro giúp người dùng tập trung vào công việc.
- **Thống kê:** Hiển thị biểu đồ trực quan về tỷ lệ hoàn thành công việc và xu hướng tập trung theo tuần.
- **Tìm kiếm nâng cao:** Hỗ trợ tìm kiếm bằng từ khóa hoặc bộ lọc thông minh, ví dụ: `p:high` để tìm công việc có mức ưu tiên cao.

### 4. An toàn và bảo mật

- **Khóa PIN:** Bảo vệ dữ liệu cá nhân khỏi các truy cập không mong muốn.
- **Thùng rác:** Cho phép khôi phục các lịch trình đã xóa trong vòng 7 ngày trước khi bị xóa vĩnh viễn.

### 5. Quản lý dữ liệu

- **Sao lưu và khôi phục:** Xuất hoặc nhập dữ liệu thông qua file JSON để hạn chế mất mát dữ liệu.
- **Xuất báo cáo:** Hỗ trợ xuất danh sách công việc dưới định dạng **CSV** hoặc **PDF** để lưu trữ và in ấn.

---

## Công nghệ sử dụng

Dự án được phát triển bằng ngôn ngữ **Java** với các công nghệ và thư viện sau:

- **Kiến trúc:** MVC/MVP kết hợp với `ContentProvider` để quản lý dữ liệu.
- **Cơ sở dữ liệu:** SQLite, hỗ trợ lưu trữ cục bộ an toàn và nhanh chóng.
- **UI/UX:**
  - Material Design 3.
  - ViewPager2 và TabLayout.
  - Fragments và CoordinatorLayout.
- **Thư viện bên thứ ba:**
  - `Glide`: Tải và hiển thị hình ảnh hiệu quả.
  - `MPAndroidChart`: Hiển thị biểu đồ thống kê.
  - `Material CalendarView`: Hiển thị lịch trình trực quan.
  - `ThreeTenABP`: Xử lý ngày giờ hiện đại.
  - `Gson`: Đọc và ghi dữ liệu JSON.

---

## Hình ảnh minh họa

| Sao lưu dữ liệu | Quản lý lịch trình | Cài đặt | Thống kê |
|:---:|:---:|:---:|:---:|
| <img src="image/Backup.jpg" width="180" alt="Backup Screen"/> | <img src="image/ScheduleManagement.jpg" width="180" alt="Schedule Management Screen"/> | <img src="image/Settings.jpg" width="180" alt="Settings Screen"/> | <img src="image/Statistics.jpg" width="180" alt="Statistics Screen"/> |

---

## Cài đặt và sử dụng

### Yêu cầu hệ thống

- Android SDK 26, tương ứng Android 8.0, trở lên.
- Android Studio Ladybug hoặc phiên bản mới hơn.
- Thiết bị thật hoặc máy ảo Android để chạy ứng dụng.

### Các bước thực hiện

1. Clone repository về máy:

   ```bash
   git clone https://github.com/[username]/ScheduleManagementApplication.git
   ```

2. Mở thư mục dự án bằng **Android Studio**.

3. Chờ Android Studio tải dependencies và hoàn tất quá trình **Gradle Sync**.

4. Kết nối thiết bị Android hoặc khởi chạy Emulator.

5. Nhấn **Run** để cài đặt và chạy ứng dụng.

---

## Cấu trúc thư mục chính

```text
ScheduleManagementApplication/
├── app/
│   └── src/main/
│       ├── java/com/example/schedulemanager/
│       │   ├── activities/      # Các màn hình chính của ứng dụng
│       │   ├── fragments/       # Các thành phần giao diện trong Tab
│       │   ├── database/        # DatabaseHelper, Contract và Provider
│       │   ├── models/          # Các đối tượng dữ liệu
│       │   ├── adapters/        # Adapter cho RecyclerView
│       │   ├── services/        # Xử lý các tác vụ nền
│       │   ├── receivers/       # Nhận thông báo và nhắc nhở
│       │   ├── widgets/         # Xử lý Widget trên màn hình chính
│       │   ├── utils/           # Các tiện ích hỗ trợ
│       │   ├── viewmodels/      # ViewModel cho kiến trúc MVVM
│       │   └── repository/      # Lớp truy xuất dữ liệu
│       └── res/
│           ├── layout/          # Giao diện XML
│           ├── menu/            # Menu điều hướng và Toolbar
│           └── values/          # Strings, Colors và Themes
├── image/
│   ├── Backup.jpg
│   ├── ScheduleManagement.jpg
│   ├── Settings.jpg
│   └── Statistics.jpg
├── README.md
└── LICENSE
```

---

## Tiến độ phát triển

### Đã hoàn thành

#### 1. Giao diện người dùng (15/15 Activities)
- **SplashActivity** - Màn hình khởi động với logo ứng dụng
- **OnboardingActivity** - Hướng dẫn người dùng mới
- **PermissionActivity** - Quản lý quyền truy cập
- **MainActivity** - Màn hình chính với ViewPager2 và TabLayout
- **AddEditScheduleActivity** - Thêm/chỉnh sửa lịch trình (41KB - tính năng phong phú)
- **DetailActivity** - Xem chi tiết lịch trình với theme tùy chỉnh
- **CalendarActivity** - Giao diện lịch trực quan
- **SettingsActivity** - Cài đặt ứng dụng
- **BackupActivity** - Sao lưu và khôi phục dữ liệu
- **StatisticsActivity** - Thống kê và biểu đồ
- **PinLockActivity** - Bảo mật bằng mã PIN
- **CategoryManagementActivity** - Quản lý danh mục
- **TrashActivity** - Thùng rác (khôi phục trong 7 ngày)
- **ExportActivity** - Xuất dữ liệu CSV/PDF
- **BaseActivity** - Activity cơ sở cho theme và locale

#### 2. Fragments (5/5)
- **TodayFragment** - Hiển thị công việc hôm nay
- **WeeklyFragment** - Hiển thị công việc tuần này
- **AllSchedulesFragment** - Hiển thị tất cả công việc
- **SettingsFragment** - Fragment cài đặt chi tiết
- **SearchableFragment** - Interface cho tìm kiếm

#### 3. Models (7/7)
- **Schedule** - Model chính cho lịch trình (11KB - đầy đủ thuộc tính)
- **SubTask** - Tác vụ con
- **Attachment** - Đính kèm hình ảnh
- **Category** - Danh mục mặc định
- **CustomCategory** - Danh mục tùy chỉnh
- **Priority** - Mức độ ưu tiên
- **Recurrence** - Lịch lặp lại

#### 4. Adapters (6/6)
- **ScheduleAdapter** - Hiển thị danh sách lịch trình
- **SubTaskAdapter** - Quản lý tác vụ con (chỉnh sửa)
- **DetailSubTaskAdapter** - Hiển thị tác vụ con (chi tiết)
- **AttachmentAdapter** - Quản lý đính kèm
- **CategoryAdapter** - Quản lý danh mục
-  **IconAdapter** - Chọn biểu tượng

#### 5. Database & Data Management (3/3)
- **DatabaseHelper** - Quản lý SQLite
- **ScheduleContract** - Định nghĩa schema
- **ScheduleProvider** - ContentProvider cho dữ liệu

#### 6. Utilities (13/13)
- **NotificationHelper** - Quản lý thông báo
- **ReminderScheduler** - Lên lịch nhắc nhở
- **PreferenceManager** - Quản lý cài đặt
- **BackupManager** - Sao lưu/khôi phục
- **ExportUtils** - Xuất CSV/PDF
- **DateTimeUtils** - Xử lý ngày giờ
- **LocaleHelper** - Đa ngôn ngữ
- **QuickAddParser** - Phân tích cú pháp thêm nhanh (11KB)
- **CalendarSyncHelper** - Đồng bộ lịch hệ thống
- **SwipeCallbacks** - Vuốt để xóa/hoàn thành
- **AppExecutors** - Quản lý luồng
- **IntentKeys** - Hằng số Intent
- **WidgetUtils** - Tiện ích Widget

#### 7. Background Services (3/3)
-  **ReminderReceiver** - Nhận thông báo nhắc nhở
-  **MidnightUpdateReceiver** - Cập nhật nửa đêm
-  **BootReceiver** - Khởi động lại nhắc nhở sau reboot

#### 8. Widgets (2/2)
-  **ScheduleWidgetProvider** - Widget màn hình chính
-  **WidgetService** - Dịch vụ cập nhật widget

#### 9. Architecture Components (3/3)
-  **ViewModel** - 2 ViewModels cho MVVM
-  **Repository** - Lớp truy xuất dữ liệu
-  **LiveData** - Quan sát dữ liệu thời gian thực

#### 10. Layouts & Resources (31+ layouts)
-  15 Activity layouts
-  5 Dialog layouts
-  7 Item layouts
-  4+ Fragment/Widget layouts
-  Đa ngôn ngữ (values, values-vi)
-  Material Design 3 themes

### Thống kê dự án

- **Tổng Activities:** 15
- **Tổng Fragments:** 5
- **Tổng Models:** 7
- **Tổng Adapters:** 6
- **Tổng Utilities:** 13
- **Tổng Layouts:** 31+
- **Tổng Receivers:** 3
- **Tổng Widgets:** 2
- **Dòng code ước tính:** ~15,000+ dòng Java
- **Tỷ lệ hoàn thành:** **100%**

### Các tính năng đặc biệt đã triển khai

1. **Quick Add Parser** - Thêm lịch trình nhanh bằng ngôn ngữ tự nhiên
2. **Advanced Search** - Tìm kiếm thông minh với bộ lọc (p:high, c:work, etc.)
3. **Swipe Gestures** - Vuốt để xóa hoặc đánh dấu hoàn thành
4. **Material Design 3** - Giao diện hiện đại với Dynamic Colors
5. **ViewBinding** - Truy cập view an toàn và hiệu quả
6. **Dark Mode** - Chế độ tối tự động theo hệ thống
7. **Widget Support** - Widget màn hình chính với RemoteViews
8. **Exact Alarms** - Nhắc nhở chính xác với AlarmManager
9. **File Provider** - Chia sẻ file an toàn
10. **WorkManager** - Xử lý tác vụ nền đáng tin cậy

### Phiên bản hiện tại

- **Version Code:** 1
- **Version Name:** 1.0
- **Min SDK:** 28 (Android 9.0)
- **Target SDK:** 35 (Android 15)
- **Compile SDK:** 35

---

## Đóng góp

Mọi đóng góp nhằm cải thiện ứng dụng đều được chào đón. Bạn có thể:

- Tạo **Issue** để báo lỗi hoặc đề xuất tính năng mới.
- Gửi **Pull Request** để đóng góp mã nguồn cho dự án.

---

## Giấy phép

Dự án được phát hành theo giấy phép [MIT License](LICENSE).

---

<p align="center">
  Developed by <b>TranHoangDuy - VirusBetaTester</b>
</p>