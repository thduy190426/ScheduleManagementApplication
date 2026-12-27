# ScheduleManager

ScheduleManager là ứng dụng Android quản lý lịch trình và công việc, giúp người dùng tối ưu thời gian, theo dõi tác vụ hằng ngày và nâng cao năng suất.

## Mục lục

- [Ảnh màn hình](#ảnh-màn-hình)
- [Tính năng](#tính-năng)
- [Công nghệ sử dụng](#công-nghệ-sử-dụng)
- [Kiến trúc](#kiến-trúc)
- [Cấu trúc thành phần](#cấu-trúc-thành-phần)
- [Yêu cầu hệ thống](#yêu-cầu-hệ-thống)
- [Cài đặt và Build](#cài-đặt-và-build)
- [Điểm nổi bật kỹ thuật](#điểm-nổi-bật-kỹ-thuật)
- [Đóng góp](#đóng-góp)
- [Changelog](#changelog)
- [Giấy phép và liên hệ](#giấy-phép-và-liên-hệ)

## Ảnh màn hình

| Quản lý lịch trình | Thống kê | Sao lưu | Cài đặt |
|:---:|:---:|:---:|:---:|
| <img src="image/ScheduleManagement.jpg" alt="Màn hình quản lý lịch trình" width="200"> | <img src="image/Statistics.jpg" alt="Màn hình thống kê" width="200"> | <img src="image/Backup.jpg" alt="Màn hình sao lưu" width="200"> | <img src="image/Settings.jpg" alt="Màn hình cài đặt" width="200"> |

## Tính năng

### Quản lý lịch trình
- Thêm, sửa, xóa và xem chi tiết công việc.
- Phân loại theo danh mục (Công việc, Cá nhân, Học tập, Sức khỏe,...) và mức ưu tiên (Cao, Trung bình, Thấp).
- Lặp lại hằng ngày, hằng tuần, hằng tháng hoặc tùy chỉnh.
- Chia công việc lớn thành tác vụ con; đính kèm hình ảnh, PDF hoặc âm thanh.

### Giao diện và trải nghiệm
- Các tab Hôm nay, Hằng ngày, Tuần này, Tháng này và Tất cả.
- Calendar View cho kế hoạch dài hạn; Timeline View hỗ trợ kéo thả để đổi ngày.
- Dark Mode, tiếng Việt và tiếng Anh, hướng dẫn cho người dùng mới.
- 4 widget trên màn hình chính.
- App Shortcuts: Thêm mới, Xem hôm nay, Lịch, Thống kê.

### Năng suất và phân tích
- Biểu đồ tròn và cột về tỷ lệ hoàn thành, xu hướng làm việc.
- Biểu đồ phân bổ thời gian thực tế theo danh mục.
- Thêm nhanh bằng ngôn ngữ tự nhiên (Google ML Kit).
- Tìm kiếm theo bộ lọc, ví dụ `p:high` (mức ưu tiên) hoặc `d:2024` (năm).
- Đồng bộ với Lịch hệ thống.

### Quản lý dữ liệu
- Thùng rác cho phép khôi phục trong 7 ngày trước khi xóa vĩnh viễn.
- Sao lưu và khôi phục qua file JSON.
- Xuất danh sách công việc ra CSV hoặc PDF.

## Công nghệ sử dụng

| Hạng mục | Chi tiết |
|---|---|
| Ngôn ngữ | Java 11 |
| Build | Gradle 9.1.1, Version Catalog, ProGuard |
| Android SDK | Min 28 (Android 9), Target 35 (Android 15), Compile 35 |
| Database | SQLite, FTS4, Content Provider |
| Lưu trữ khác | SharedPreferences, File Provider |
| Tác vụ nền | WorkManager 2.9.1, AlarmManager, BroadcastReceiver |

**Thư viện:**

- **AndroidX:** AppCompat 1.7.0, ConstraintLayout 2.2.0, RecyclerView 1.3.2, ViewPager2 1.1.0, Core SplashScreen 1.0.1
- **Giao diện:** Material Components 1.12.0, Lottie 6.7.1, Glide 4.16.0
- **Biểu đồ và lịch:** MPAndroidChart 3.1.0, Material CalendarView 2.0.1
- **Khác:** ThreeTenABP 1.4.7, ML Kit Entity Extraction 16.0.0-beta6, Timber 5.0.1

## Kiến trúc

Ứng dụng theo mô hình **MVVM** kết hợp Repository, Singleton (DatabaseHelper, PreferenceManager) và Observer.

```
Presentation (Activities/Fragments)
        ↓
ViewModel
        ↓
Repository
        ↓
Data Source (SQLite, SharedPreferences, File System)
```

**Luồng dữ liệu:** thao tác người dùng → ViewModel (nếu có) → Repository/Helper → DatabaseHelper/ContentProvider → LiveData/Observer → cập nhật giao diện.

```
com.clnl.schedulemanager/
├── activities/   # 15 Activities
├── fragments/    # 7 Fragments
├── adapters/     # 9 RecyclerView Adapters
├── models/       # 7 Data Models
├── database/     # Database Helper, Contract, Provider
├── utils/        # 15 Utility Classes
├── receivers/    # 3 Broadcast Receivers
├── services/     # 3 Background Workers
└── widgets/      # 4 App Widgets
```

## Cấu trúc thành phần

### Activities

| Activity | Chức năng |
|---|---|
| SplashActivity | Màn hình khởi động với Lottie |
| OnboardingActivity | Hướng dẫn người dùng mới |
| MainActivity | Màn hình chính, ViewPager2, Navigation Drawer |
| AddEditScheduleActivity | Thêm, sửa lịch trình có validation |
| DetailActivity | Chi tiết và quản lý tác vụ con |
| CalendarActivity | Lịch tháng |
| SettingsActivity | Cài đặt |
| BackupActivity | Sao lưu, khôi phục |
| StatisticsActivity | Thống kê và biểu đồ |
| CategoryManagementActivity | Quản lý danh mục tùy chỉnh |
| TrashActivity | Thùng rác |
| ExportActivity | Xuất CSV/PDF |
| LicenseActivity | Thông tin giấy phép |
| PermissionActivity | Yêu cầu quyền |
| BaseActivity | Activity cơ sở, xử lý Locale |

### Fragments

| Fragment | Chức năng |
|---|---|
| TodayFragment | Công việc hôm nay |
| DailyFragment | Xem theo ngày với DatePicker |
| WeeklyFragment | Timeline tuần, kéo thả |
| MonthlyFragment | Xem theo tháng |
| AllSchedulesFragment | Toàn bộ lịch trình, có bộ lọc |
| SettingsFragment | Fragment cài đặt |
| SearchableFragment | Interface tìm kiếm và sắp xếp |

### Models và Adapters

- **Models:** Schedule (Parcelable, Builder), SubTask, Attachment, Category, CustomCategory, Priority, Recurrence.
- **Adapters:** ScheduleAdapter, TimelineAdapter, SubTaskAdapter, DetailSubTaskAdapter, AttachmentAdapter, CategoryAdapter, IconAdapter, TimeAllocationAdapter, SearchSuggestionAdapter.

### Utilities

| Nhóm | Class |
|---|---|
| Nhắc nhở và tác vụ nền | NotificationHelper, ReminderScheduler, WorkManagerHelper, AppExecutors |
| Dữ liệu | PreferenceManager, BackupHelper, ExportHelper, CalendarSyncHelper |
| Xử lý ngôn ngữ, thời gian | DateTimeUtils, LocaleHelper, QuickAddParser |
| Giao diện và hệ thống | ShortcutHelper, SwipeHelper, WidgetHelper, IntentKeys |

### Receivers, Workers và Widgets

- **Receivers:** ReminderReceiver (nhắc nhở và actions), MidnightUpdateReceiver (cập nhật ngày mới), BootReceiver (lên lịch lại sau khởi động).
- **Workers:** MidnightUpdateWorker, DataCleanupWorker, RescheduleWorker.
- **Widgets:** ScheduleWidget, HighPriorityWidget, ProgressWidget, CalendarWidget.

## Yêu cầu hệ thống

**Phát triển:** Android Studio Ladybug (2024.2.1) trở lên, JDK 17 trở lên, Android SDK 35.

**Thiết bị:** Android 9.0 trở lên, RAM tối thiểu 2GB, 50MB trống.

**Quyền:**

- `POST_NOTIFICATIONS` (Android 13+)
- `SCHEDULE_EXACT_ALARM` (Android 12+)
- `READ_EXTERNAL_STORAGE` (file đính kèm)
- `WRITE_EXTERNAL_STORAGE` (Android 9)

## Cài đặt và Build

```bash
git clone https://github.com/thduy190426/ScheduleManagementApplication.git
cd ScheduleManagementApplication
```

1. Trong Android Studio, chọn **File > Open** và mở thư mục vừa clone.
2. Chờ Gradle sync hoàn tất.
3. Kết nối thiết bị (bật USB Debugging) hoặc tạo AVD.
4. Nhấn **Run** (Shift + F10).

```bash
./gradlew assembleDebug          # app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease        # app/build/outputs/apk/release/app-release.apk
./gradlew test                   # Unit tests
./gradlew connectedAndroidTest   # Instrumented tests
```

Bản release bật `minifyEnabled` và `shrinkResources`, đồng thời tự loại bỏ log Timber.

## Điểm nổi bật kỹ thuật

- **Logging:** Timber tự gắn TAG theo tên class và bị loại khỏi bản release, tránh lộ thông tin nhạy cảm.
- **Tác vụ nền:** WorkManager cho tác vụ định kỳ, AlarmManager cho nhắc nhở chính xác, tự lên lịch lại sau khi khởi động.
- **Database:** FTS4, index và transaction để tăng tốc truy vấn, đảm bảo toàn vẹn dữ liệu.
- **Hiệu năng giao diện:** ViewBinding, ViewHolder, DiffUtil, cache ảnh bằng Glide.
- **Bảo mật:** ProGuard, File Provider, dữ liệu lưu cục bộ và không tải lên server.
- **Đa ngôn ngữ:** đổi ngôn ngữ khi đang chạy, định dạng ngày giờ theo locale, sẵn sàng cho RTL.
- **Android hiện đại:** Dynamic Colors, SplashScreen API, Predictive Back.

## Đóng góp

1. Fork repository.
2. Tạo branch: `git checkout -b feature/TenTinhNang`
3. Commit: `git commit -m 'Thêm tính năng X'`
4. Push: `git push origin feature/TenTinhNang`
5. Tạo Pull Request.

**Coding standards:** theo Java Code Conventions, dùng Timber thay cho Log, ViewBinding cho mọi layout, comment code phức tạp, viết unit test cho business logic.

**Báo lỗi:** tạo GitHub Issue gồm phiên bản Android, model thiết bị, các bước tái hiện, kết quả mong đợi và thực tế, ảnh chụp (nếu có).

## Changelog

### Version 1.0 (hiện tại)

- Hoàn thiện các tính năng cốt lõi, hỗ trợ Android 15 (API 35).
- Material Design 3, Dark Mode, đa ngôn ngữ VI/EN, 4 widget.
- Tích hợp Timber, ML Kit, WorkManager và tối ưu ProGuard rules.

## Giấy phép và liên hệ

Dự án được phát triển cho mục đích học tập và nghiên cứu.

- **Developer:** 3CLNL Team
- **GitHub:** [thduy190426](https://github.com/thduy190426)
- **Repository:** [ScheduleManagementApplication](https://github.com/thduy190426/ScheduleManagementApplication)
