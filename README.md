# ScheduleManager

ScheduleManager là một ứng dụng quản lý lịch trình và công việc hiện đại dành cho Android. Ứng dụng giúp người dùng tối ưu hóa thời gian, theo dõi các tác vụ hằng ngày và nâng cao năng suất thông qua giao diện trực quan cùng các tính năng quản lý thông minh.

---

## Mục lục

- [Các tính năng nổi bật](#các-tính-năng-nổi-bật)
- [Công nghệ sử dụng](#công-nghệ-sử-dụng)
- [Kiến trúc ứng dụng](#kiến-trúc-ứng-dụng)
- [Cấu trúc thành phần](#cấu-trúc-thành-phần)
- [Yêu cầu hệ thống](#yêu-cầu-hệ-thống)
- [Cài đặt và Sử dụng](#cài-đặt-và-sử-dụng)
- [Hướng dẫn Build](#hướng-dẫn-build)
- [Tính năng nổi bật kỹ thuật](#tính-năng-nổi-bật-kỹ-thuật)
- [Đóng góp](#đóng-góp)
- [Giấy phép](#giấy-phép)

---

## Các tính năng nổi bật

### 1. Quản lý lịch trình thông minh

- **CRUD công việc:** Thêm, sửa, xóa và xem chi tiết lịch trình một cách dễ dàng.
- **Phân loại và ưu tiên:** Sắp xếp công việc theo danh mục (Công việc, Cá nhân, Học tập, Sức khỏe,...) và theo mức độ ưu tiên (Cao, Trung bình, Thấp).
- **Lịch lặp lại:** Hỗ trợ thiết lập công việc lặp lại hằng ngày, hằng tuần, hằng tháng hoặc tùy chỉnh.
- **Tác vụ con:** Chia nhỏ công việc lớn thành nhiều bước nhỏ để dễ dàng quản lý và hoàn thành.
- **Đính kèm tập tin:** Thêm hình ảnh, file PDF hoặc âm thanh minh họa vào lịch trình.

### 2. Giao diện và trải nghiệm người dùng

- **Chế độ xem đa dạng:** Theo dõi công việc theo các tab Hôm nay, Hằng ngày, Tuần này, Tháng này hoặc Tất cả.
- **Lịch trực quan:** Giao diện lịch (Calendar View) giúp bao quát kế hoạch dài hạn.
- **Timeline View:** Xem lịch trình theo dòng thời gian chi tiết với tính năng kéo thả (drag & drop) để đổi ngày nhanh chóng.
- **Chế độ tối:** Hỗ trợ Dark Mode giúp giảm mỏi mắt và tiết kiệm pin.
- **Đa ngôn ngữ:** Hỗ trợ hoàn thiện tiếng Việt và tiếng Anh.
- **Widget tiện lợi:** 4 loại Widget khác nhau để theo dõi lịch trình, công việc ưu tiên cao và tiến độ ngay trên màn hình chính.
- **App Shortcuts:** Truy cập nhanh các chức năng (Thêm mới, Xem hôm nay, Lịch, Thống kê) ngay từ icon ứng dụng.
- **Onboarding:** Hướng dẫn người dùng mới làm quen với các chức năng chính.

### 3. Năng suất và phân tích

- **Thống kê chi tiết:** Hiển thị biểu đồ trực quan (Pie Chart, Bar Chart) về tỷ lệ hoàn thành công việc và xu hướng làm việc.
- **Phân tích thời gian:** Xem biểu đồ phân bổ thời gian thực tế cho từng danh mục công việc.
- **Đồng bộ hệ thống:** Tích hợp đồng bộ lịch trình với Lịch hệ thống (System Calendar).
- **Tìm kiếm thông minh (NLP):** Hỗ trợ thêm nhanh bằng ngôn ngữ tự nhiên sử dụng **Google ML Kit** và tìm kiếm theo bộ lọc (ví dụ: `p:high` để lọc mức ưu tiên cao, `d:2024` để lọc theo năm).

### 4. Quản lý dữ liệu và An toàn

- **Thùng rác:** Cho phép khôi phục các lịch trình đã xóa trong vòng 7 ngày trước khi bị xóa vĩnh viễn.
- **Sao lưu và khôi phục:** Xuất/Nhập dữ liệu qua file JSON để bảo vệ và chuyển đổi dữ liệu giữa các thiết bị.
- **Xuất báo cáo:** Hỗ trợ xuất danh sách công việc dưới định dạng **CSV** hoặc **PDF** chuyên nghiệp.

---

## Công nghệ sử dụng

Dự án được phát triển bằng ngôn ngữ **Java** với các công nghệ và thư viện sau:

### Core Technologies

- **Ngôn ngữ:** Java 11
- **Build System:** Gradle 9.1.1 với Version Catalog
- **Min SDK:** 28 (Android 9.0 Pie)
- **Target SDK:** 35 (Android 15)
- **Compile SDK:** 35

### Architecture & Design Patterns

- **Kiến trúc:** MVVM (Model-View-ViewModel)
- **Repository Pattern:** Quản lý nguồn dữ liệu tập trung
- **LiveData:** Quan sát và cập nhật dữ liệu reactive
- **ViewBinding:** Binding view an toàn và hiệu quả
- **Singleton Pattern:** DatabaseHelper, PreferenceManager
- **Observer Pattern:** Cập nhật UI tự động

### Database & Storage

- **SQLite:** Cơ sở dữ liệu quan hệ local
- **FTS4 (Full-Text Search):** Tìm kiếm văn bản nhanh chóng
- **Content Provider:** Chia sẻ dữ liệu an toàn
- **SharedPreferences:** Lưu trữ cài đặt người dùng
- **File Provider:** Quản lý file đính kèm an toàn

### UI/UX Libraries

- **Material Design 3:** Giao diện hiện đại theo chuẩn Google
- **AndroidX Libraries:**
  - AppCompat 1.7.0
  - Material Components 1.12.0
  - ConstraintLayout 2.2.0
  - RecyclerView 1.3.2
  - ViewPager2 1.1.0
  - Core SplashScreen 1.0.1
- **Lottie 6.7.1:** Animation vector mượt mà
- **Glide 4.16.0:** Tải và cache hình ảnh hiệu quả

### Background Processing

- **WorkManager 2.9.1:** Quản lý tác vụ nền đáng tin cậy
- **AlarmManager:** Lên lịch nhắc nhở chính xác
- **BroadcastReceiver:** Xử lý sự kiện hệ thống (Boot, Midnight Update)

### Third-party Libraries

- **MPAndroidChart v3.1.0:** Biểu đồ thống kê chuyên nghiệp
- **Material CalendarView 2.0.1:** Lịch tương tác trực quan
- **ThreeTenABP 1.4.7:** Xử lý ngày giờ hiện đại (JSR-310 backport)
- **Google ML Kit Entity Extraction 16.0.0-beta6:** Phân tích ngôn ngữ tự nhiên
- **Timber 5.0.1:** Logging thông minh và tối ưu

### Development Tools

- **ProGuard:** Obfuscation và tối ưu code cho Release build
- **Timber:** Debug logging tự động tắt trong Production
- **Version Catalog:** Quản lý dependencies tập trung

---

## Kiến trúc ứng dụng

### Tổng quan kiến trúc

```
Presentation Layer (Activities/Fragments)
         |
         v
   ViewModel Layer
         |
         v
  Repository Layer
         |
         v
  Data Source Layer (SQLite, SharedPreferences, File System)
```

### Package Structure

```
com.clnl.schedulemanager/
├── activities/          # 15 Activities
├── fragments/           # 7 Fragments
├── adapters/            # 9 RecyclerView Adapters
├── models/              # 7 Data Models
├── database/            # Database Helper, Contract, Provider
├── utils/               # 15 Utility Classes
├── receivers/           # 3 Broadcast Receivers
├── services/            # 3 Background Workers
└── widgets/             # 4 App Widgets
```

### Data Flow

1. **User Interaction** → Activity/Fragment
2. **UI Event** → ViewModel (if applicable)
3. **Business Logic** → Repository/Helper
4. **Data Access** → DatabaseHelper/ContentProvider
5. **Data Update** → LiveData/Observer
6. **UI Refresh** → Adapter/View Update

---

## Cấu trúc thành phần

### Activities (15)

- **SplashActivity:** Màn hình khởi động với Lottie animation
- **OnboardingActivity:** Hướng dẫn người dùng mới
- **MainActivity:** Màn hình chính với ViewPager2 và Navigation Drawer
- **AddEditScheduleActivity:** Thêm/Sửa lịch trình với validation
- **DetailActivity:** Xem chi tiết và quản lý subtasks
- **CalendarActivity:** Lịch tháng với Material CalendarView
- **SettingsActivity:** Cài đặt ứng dụng
- **BackupActivity:** Sao lưu/Khôi phục dữ liệu
- **StatisticsActivity:** Thống kê với biểu đồ
- **CategoryManagementActivity:** Quản lý danh mục tùy chỉnh
- **TrashActivity:** Thùng rác với RecyclerView
- **ExportActivity:** Xuất CSV/PDF
- **LicenseActivity:** Thông tin giấy phép
- **PermissionActivity:** Yêu cầu quyền
- **BaseActivity:** Activity cơ sở với Locale handling

### Fragments (7)

- **TodayFragment:** Hiển thị công việc hôm nay
- **DailyFragment:** Xem theo ngày với DatePicker
- **WeeklyFragment:** Timeline tuần với drag & drop
- **MonthlyFragment:** Xem theo tháng
- **AllSchedulesFragment:** Tất cả lịch trình với filter
- **SettingsFragment:** Fragment cài đặt trong PreferenceActivity
- **SearchableFragment:** Interface cho tìm kiếm và sắp xếp

### Models (7)

- **Schedule:** Model chính với Parcelable, Builder pattern
- **SubTask:** Công việc con
- **Attachment:** File đính kèm (Image, PDF, Audio)
- **Category:** Enum danh mục mặc định
- **CustomCategory:** Danh mục tùy chỉnh
- **Priority:** Enum mức ưu tiên
- **Recurrence:** Enum lặp lại

### Adapters (9)

- **ScheduleAdapter:** RecyclerView cho danh sách lịch trình
- **TimelineAdapter:** Timeline view với ItemTouchHelper
- **SubTaskAdapter:** Danh sách subtask trong AddEdit
- **DetailSubTaskAdapter:** Subtask trong Detail với checkbox
- **AttachmentAdapter:** Hiển thị file đính kèm
- **CategoryAdapter:** Grid danh mục
- **IconAdapter:** Chọn icon cho category
- **TimeAllocationAdapter:** Biểu đồ phân bổ thời gian
- **SearchSuggestionAdapter:** Gợi ý tìm kiếm với CursorAdapter

### Utilities (15)

- **NotificationHelper:** Quản lý notification channels
- **ReminderScheduler:** Lên lịch nhắc nhở với AlarmManager
- **PreferenceManager:** Quản lý SharedPreferences
- **ShortcutHelper:** Dynamic shortcuts (Android 7.1+)
- **WorkManagerHelper:** Quản lý periodic tasks
- **BackupHelper:** Backup/Restore JSON
- **ExportHelper:** Xuất CSV/PDF
- **DateTimeUtils:** Xử lý ngày giờ với ThreeTen
- **LocaleHelper:** Đa ngôn ngữ runtime
- **QuickAddParser:** NLP với ML Kit
- **CalendarSyncHelper:** Đồng bộ System Calendar
- **SwipeHelper:** ItemTouchHelper callback
- **AppExecutors:** Thread pool management
- **IntentKeys:** Constants cho Intent extras
- **WidgetHelper:** Cập nhật widgets

### Receivers (3)

- **ReminderReceiver:** Xử lý nhắc nhở và actions
- **MidnightUpdateReceiver:** Cập nhật ngày mới
- **BootReceiver:** Reschedule sau khi khởi động

### Services (3)

- **MidnightUpdateWorker:** WorkManager cho midnight update
- **DataCleanupWorker:** Dọn dẹp dữ liệu định kỳ
- **RescheduleWorker:** Reschedule reminders

### Widgets (4)

- **ScheduleWidget:** Danh sách lịch trình
- **HighPriorityWidget:** Công việc ưu tiên cao
- **ProgressWidget:** Tiến độ hoàn thành
- **CalendarWidget:** Lịch mini

---

## Yêu cầu hệ thống

### Yêu cầu phát triển

- **Android Studio:** Ladybug (2024.2.1) hoặc mới hơn
- **JDK:** 11 hoặc 17
- **Gradle:** 9.1.1 (được quản lý bởi wrapper)
- **Android SDK:**
  - Min SDK: 28 (Android 9.0)
  - Target SDK: 35 (Android 15)
  - Compile SDK: 35

### Yêu cầu thiết bị

- **Android Version:** 9.0 (Pie) trở lên
- **RAM:** Tối thiểu 2GB
- **Storage:** 50MB trống
- **Permissions:**
  - POST_NOTIFICATIONS (Android 13+)
  - SCHEDULE_EXACT_ALARM (Android 12+)
  - READ_EXTERNAL_STORAGE (cho attachments)
  - WRITE_EXTERNAL_STORAGE (Android 9)

---

## Cài đặt và Sử dụng

### Clone Repository

```bash
git clone https://github.com/thduy190426/ScheduleManagementApplication.git
cd ScheduleManagementApplication
```

### Mở trong Android Studio

1. Mở Android Studio Ladybug hoặc mới hơn
2. Chọn **File > Open**
3. Chọn thư mục project đã clone
4. Chờ Gradle sync hoàn tất

### Chạy ứng dụng

1. Kết nối thiết bị Android (USB Debugging) hoặc tạo AVD
2. Chọn device trong toolbar
3. Nhấn **Run** (Shift + F10) hoặc biểu tượng Play

---

## Hướng dẫn Build

### Debug Build

```bash
./gradlew assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`

### Release Build

```bash
./gradlew assembleRelease
```

APK output: `app/build/outputs/apk/release/app-release.apk`

### Build với ProGuard

Release build tự động bật:
- **minifyEnabled:** true (ProGuard obfuscation)
- **shrinkResources:** true (Loại bỏ resources không dùng)
- **Timber logs:** Tự động bị strip trong Release

### Chạy Tests

```bash
# Unit tests
./gradlew test

# Instrumented tests
./gradlew connectedAndroidTest
```

---

## Tính năng nổi bật kỹ thuật

### 1. Smart Logging với Timber

- Tự động gắn TAG là tên class
- Tự động tắt hoàn toàn trong Release build nhờ ProGuard
- String formatting thay vì concatenation
- Không leak thông tin nhạy cảm trong production

### 2. Background Processing

- **WorkManager:** Periodic tasks (midnight update, data cleanup)
- **AlarmManager:** Exact alarms cho reminders
- **Constraints:** Battery-aware scheduling
- **Boot persistence:** Tự động reschedule sau reboot

### 3. Database Optimization

- **FTS4:** Full-text search nhanh chóng
- **Indexes:** Tối ưu query performance
- **Transactions:** Đảm bảo data integrity
- **Content Provider:** Chia sẻ dữ liệu an toàn

### 4. UI Performance

- **ViewBinding:** Compile-time safety, no findViewById
- **RecyclerView:** ViewHolder pattern, DiffUtil
- **Glide:** Image caching và memory management
- **Lottie:** Vector animations không tốn resources

### 5. Security & Privacy

- **ProGuard:** Code obfuscation
- **File Provider:** Secure file sharing
- **No logging in Release:** Timber auto-strip
- **Local storage:** Không upload data lên server

### 6. Internationalization

- Runtime locale switching
- Hỗ trợ đầy đủ Tiếng Việt và Tiếng Anh
- RTL layout ready
- Date/Time formatting theo locale

### 7. Modern Android Features

- **Material Design 3:** Theming, Dynamic Colors
- **Dark Mode:** System-aware theme switching
- **SplashScreen API:** Chuẩn Android 12+
- **Predictive Back:** Gesture navigation
- **App Shortcuts:** Quick actions
- **Widgets:** 4 loại widget responsive

---

## Đóng góp

### Quy trình đóng góp

1. Fork repository
2. Tạo branch mới: `git checkout -b feature/TenTinhNang`
3. Commit changes: `git commit -m 'Thêm tính năng X'`
4. Push to branch: `git push origin feature/TenTinhNang`
5. Tạo Pull Request

### Coding Standards

- Follow Java Code Conventions
- Sử dụng Timber thay vì Log
- ViewBinding cho tất cả layouts
- Comment code phức tạp
- Viết unit tests cho business logic

### Bug Reports

Báo cáo bug qua GitHub Issues với thông tin:
- Android version
- Device model
- Steps to reproduce
- Expected vs Actual behavior
- Screenshots (nếu có)

---

## Giấy phép

Dự án này được phát triển cho mục đích học tập và nghiên cứu.

---

## Thông tin liên hệ

- **Developer:** 3CLNL Team
- **GitHub:** [thduy190426](https://github.com/thduy190426)
- **Repository:** [ScheduleManagementApplication](https://github.com/thduy190426/ScheduleManagementApplication)

---

## Changelog

### Version 1.0 (Current)

- Hoàn thiện tất cả tính năng cốt lõi
- Tích hợp Timber cho logging
- Tối ưu ProGuard rules
- Hỗ trợ Android 15 (API 35)
- Material Design 3
- Dark Mode hoàn chỉnh
- Đa ngôn ngữ (VI/EN)
- 4 App Widgets
- ML Kit NLP integration
- WorkManager background tasks

---

<p align="center">
  Developed by <b>3CLNL</b>
</p>
