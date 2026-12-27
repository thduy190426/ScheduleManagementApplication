# ScheduleManager

> Bấm vào ngôn ngữ để mở hoặc đóng nội dung · Click a language to expand or collapse it.

<details open>
<summary><b>🇻🇳 Tiếng Việt</b></summary>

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

</details>

<details>
<summary><b>English</b></summary>

ScheduleManager is an Android app for managing schedules and tasks, helping users make better use of their time, track daily tasks and boost productivity.

## Table of Contents

- [Screenshots](#screenshots)
- [Features](#features)
- [Tech Stack](#tech-stack)
- [Architecture](#architecture)
- [Components](#components)
- [System Requirements](#system-requirements)
- [Installation and Build](#installation-and-build)
- [Technical Highlights](#technical-highlights)
- [Contributing](#contributing)
- [Changelog](#changelog-1)
- [License and Contact](#license-and-contact)

## Screenshots

| Schedule Management | Statistics | Backup | Settings |
|:---:|:---:|:---:|:---:|
| <img src="image/ScheduleManagement.jpg" alt="Schedule management screen" width="200"> | <img src="image/Statistics.jpg" alt="Statistics screen" width="200"> | <img src="image/Backup.jpg" alt="Backup screen" width="200"> | <img src="image/Settings.jpg" alt="Settings screen" width="200"> |

## Features

### Schedule Management
- Create, edit, delete and view task details.
- Organize by category (Work, Personal, Study, Health, etc.) and priority (High, Medium, Low).
- Repeat daily, weekly, monthly or on a custom schedule.
- Break large tasks into subtasks; attach images, PDFs or audio files.

### Interface and Experience
- Tabs for Today, Daily, This Week, This Month and All.
- Calendar View for long-term planning; Timeline View with drag and drop to change dates.
- Dark Mode, Vietnamese and English, onboarding for new users.
- 4 home screen widgets.
- App Shortcuts: Add New, View Today, Calendar, Statistics.

### Productivity and Analytics
- Pie and bar charts showing completion rates and work trends.
- Charts of actual time allocation by category.
- Natural language quick add (Google ML Kit).
- Filtered search, such as `p:high` (priority) or `d:2024` (year).
- Sync with the System Calendar.

### Data Management
- Trash bin keeps deleted items for 7 days before permanent removal.
- Backup and restore using JSON files.
- Export task lists to CSV or PDF.

## Tech Stack

| Category | Details |
|---|---|
| Language | Java 11 |
| Build | Gradle 9.1.1, Version Catalog, ProGuard |
| Android SDK | Min 28 (Android 9), Target 35 (Android 15), Compile 35 |
| Database | SQLite, FTS4, Content Provider |
| Other storage | SharedPreferences, File Provider |
| Background work | WorkManager 2.9.1, AlarmManager, BroadcastReceiver |

**Libraries:**

- **AndroidX:** AppCompat 1.7.0, ConstraintLayout 2.2.0, RecyclerView 1.3.2, ViewPager2 1.1.0, Core SplashScreen 1.0.1
- **UI:** Material Components 1.12.0, Lottie 6.7.1, Glide 4.16.0
- **Charts and calendar:** MPAndroidChart 3.1.0, Material CalendarView 2.0.1
- **Other:** ThreeTenABP 1.4.7, ML Kit Entity Extraction 16.0.0-beta6, Timber 5.0.1

## Architecture

The app follows **MVVM** combined with the Repository, Singleton (DatabaseHelper, PreferenceManager) and Observer patterns.

```
Presentation (Activities/Fragments)
        ↓
ViewModel
        ↓
Repository
        ↓
Data Source (SQLite, SharedPreferences, File System)
```

**Data flow:** user action → ViewModel (if applicable) → Repository/Helper → DatabaseHelper/ContentProvider → LiveData/Observer → UI update.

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

## Components

### Activities

| Activity | Purpose |
|---|---|
| SplashActivity | Splash screen with Lottie |
| OnboardingActivity | Guide for new users |
| MainActivity | Main screen, ViewPager2, Navigation Drawer |
| AddEditScheduleActivity | Add and edit schedules with validation |
| DetailActivity | Details and subtask management |
| CalendarActivity | Monthly calendar |
| SettingsActivity | Settings |
| BackupActivity | Backup and restore |
| StatisticsActivity | Statistics and charts |
| CategoryManagementActivity | Custom category management |
| TrashActivity | Trash bin |
| ExportActivity | CSV/PDF export |
| LicenseActivity | License information |
| PermissionActivity | Permission requests |
| BaseActivity | Base activity with locale handling |

### Fragments

| Fragment | Purpose |
|---|---|
| TodayFragment | Today's tasks |
| DailyFragment | Daily view with DatePicker |
| WeeklyFragment | Weekly timeline with drag and drop |
| MonthlyFragment | Monthly view |
| AllSchedulesFragment | All schedules with filters |
| SettingsFragment | Settings fragment |
| SearchableFragment | Search and sort interface |

### Models and Adapters

- **Models:** Schedule (Parcelable, Builder), SubTask, Attachment, Category, CustomCategory, Priority, Recurrence.
- **Adapters:** ScheduleAdapter, TimelineAdapter, SubTaskAdapter, DetailSubTaskAdapter, AttachmentAdapter, CategoryAdapter, IconAdapter, TimeAllocationAdapter, SearchSuggestionAdapter.

### Utilities

| Group | Classes |
|---|---|
| Reminders and background tasks | NotificationHelper, ReminderScheduler, WorkManagerHelper, AppExecutors |
| Data | PreferenceManager, BackupHelper, ExportHelper, CalendarSyncHelper |
| Language and time | DateTimeUtils, LocaleHelper, QuickAddParser |
| UI and system | ShortcutHelper, SwipeHelper, WidgetHelper, IntentKeys |

### Receivers, Workers and Widgets

- **Receivers:** ReminderReceiver (reminders and actions), MidnightUpdateReceiver (new day updates), BootReceiver (reschedules after reboot).
- **Workers:** MidnightUpdateWorker, DataCleanupWorker, RescheduleWorker.
- **Widgets:** ScheduleWidget, HighPriorityWidget, ProgressWidget, CalendarWidget.

## System Requirements

**Development:** Android Studio Ladybug (2024.2.1) or later, JDK 17 or later, Android SDK 35.

**Device:** Android 9.0 or later, at least 2 GB of RAM, 50 MB of free storage.

**Permissions:**

- `POST_NOTIFICATIONS` (Android 13+)
- `SCHEDULE_EXACT_ALARM` (Android 12+)
- `READ_EXTERNAL_STORAGE` (attachments)
- `WRITE_EXTERNAL_STORAGE` (Android 9)

## Installation and Build

```bash
git clone https://github.com/thduy190426/ScheduleManagementApplication.git
cd ScheduleManagementApplication
```

1. In Android Studio, select **File > Open** and choose the cloned folder.
2. Wait for the Gradle sync to finish.
3. Connect a device (with USB Debugging enabled) or create an AVD.
4. Click **Run** (Shift + F10).

```bash
./gradlew assembleDebug          # app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease        # app/build/outputs/apk/release/app-release.apk
./gradlew test                   # Unit tests
./gradlew connectedAndroidTest   # Instrumented tests
```

Release builds enable `minifyEnabled` and `shrinkResources`, and automatically strip Timber logs.

## Technical Highlights

- **Logging:** Timber tags logs with the class name automatically; logs are removed from release builds to avoid leaking sensitive data.
- **Background work:** WorkManager for periodic tasks, AlarmManager for exact reminders, automatic rescheduling after reboot.
- **Database:** FTS4, indexes and transactions for fast queries and data integrity.
- **UI performance:** ViewBinding, ViewHolder, DiffUtil, image caching with Glide.
- **Security:** ProGuard, File Provider, data stored locally and never uploaded to a server.
- **Internationalization:** runtime language switching, locale-aware date and time formats, RTL-ready layouts.
- **Modern Android:** Dynamic Colors, SplashScreen API, Predictive Back.

## Contributing

1. Fork the repository.
2. Create a branch: `git checkout -b feature/FeatureName`
3. Commit: `git commit -m 'Add feature X'`
4. Push: `git push origin feature/FeatureName`
5. Open a Pull Request.

**Coding standards:** follow Java Code Conventions, use Timber instead of Log, use ViewBinding for all layouts, comment complex code, write unit tests for business logic.

**Bug reports:** open a GitHub Issue with the Android version, device model, steps to reproduce, expected and actual behavior, and screenshots (if any).

## Changelog

### Version 1.0 (current)

- Completed all core features, with Android 15 (API 35) support.
- Material Design 3, Dark Mode, Vietnamese and English, 4 widgets.
- Integrated Timber, ML Kit and WorkManager; optimized ProGuard rules.

## License and Contact

This project was developed for learning and research purposes.

- **Developer:** 3CLNL Team
- **GitHub:** [thduy190426](https://github.com/thduy190426)
- **Repository:** [ScheduleManagementApplication](https://github.com/thduy190426/ScheduleManagementApplication)

</details>
