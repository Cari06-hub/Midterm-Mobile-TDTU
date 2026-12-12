# Student Manager — Ứng dụng quản lý thông tin sinh viên thời gian thực (Firebase Firestore)

Ứng dụng Android (Java) cho môn **503074 – Phát triển ứng dụng di động**, Trường Đại học Tôn Đức Thắng.
Toàn bộ dữ liệu được lưu trên **Cloud Firestore** và mọi danh sách đều cập nhật **thời gian thực** (`addSnapshotListener`).

## Thành viên nhóm

| MSSV | Họ và tên |
|---|---|
| 52400119 | Huỳnh Ngọc Hương |
| 52400154 | Thạch Minh Sang |
| 52400001 | Khưu Tuấn Anh |

## Báo cáo

- [`docs/Report_midterm_mobile.docx`](docs/Report_midterm_mobile.docx): bản Word để chỉnh sửa.
- [`docs/Report_midterm_mobile.pdf`](docs/Report_midterm_mobile.pdf): bản PDF để xem nhanh.

Báo cáo dùng mẫu Template_VN của khoa. Các trang trước Mục lục (bìa, bìa phụ, Lời cảm ơn, Lời cam đoan, Tóm tắt, Abstract) vẫn giữ nguyên như bản mẫu để nhóm tự điền. Trước khi nộp cần:

1. Điền các trang trước Mục lục, rồi xoá các comment hướng dẫn của bản mẫu (Review → Delete → Delete All Comments in Document).
2. Chèn ảnh Hình 4.7 vào chỗ đang tô vàng.
3. Nhấn Ctrl+A rồi F9 (hoặc chuột phải vào Mục lục và các danh mục, chọn **Update Field** → **Update entire table**) để Word cập nhật số trang.
4. Xuất lại bản PDF từ Word.

## Tài khoản dùng thử

| Email | Mật khẩu | Vai trò |
|---|---|---|
| `admin@studentapp.com` | `admin123` | admin |
| `huong@studentapp.com` | `123456` | manager |
| `sang@studentapp.com` | `123456` | employee |

Tài khoản admin được tích hợp sẵn trong hệ thống: ứng dụng tự tạo tài khoản này ở lần chạy đầu tiên
(xem hàm `UserRepository.ensureDefaultAdmin`). Thông tin tài khoản admin cũng hiển thị ngay trên màn hình đăng nhập.
Các tài khoản manager và employee do admin tạo trong ứng dụng.

## Yêu cầu

- Android Studio (bản Ladybug 2024.2 trở lên)
- JDK 21 để chạy Gradle (Android Studio có thể tự tải)
- Android SDK 35 (Android Studio sẽ đề nghị tải ở lần Sync đầu tiên)
- Máy ảo hoặc điện thoại Android 7.0 (API 24) trở lên, có kết nối Internet

## Cách chạy

1. Mở thư mục project bằng Android Studio và đợi **Gradle Sync** chạy xong.
2. Gradle được cấu hình chạy bằng Java 21 (`gradle/gradle-daemon-jvm.properties`). Nếu Sync báo lỗi
   *"Cannot find a Java installation ... Java 21"*:
   - bấm vào link **Install required toolchain** trong thông báo lỗi, hoặc tự cài JDK 21
     (ví dụ Eclipse Temurin 21), sau đó
   - nếu Gradle vẫn không tìm thấy JDK đó, mở file `gradle.properties`, bỏ dấu `#` ở dòng
     `org.gradle.java.installations.paths` và sửa thành đường dẫn thư mục JDK 21 trên máy, rồi Sync lại.
3. Nếu Android Studio gợi ý nâng cấp Android Gradle Plugin, chọn **"Don't ask again for this project"**.
4. Bấm **Run ▶** và đăng nhập bằng một trong các tài khoản ở trên.

Project đã được kết nối sẵn với Firebase của nhóm (`app/google-services.json`) và luật bảo mật trong
file [`firestore.rules`](firestore.rules) đã được áp dụng, nên **không cần cấu hình Firebase**.

### Dùng Firebase project riêng (không bắt buộc)

1. Tạo project tại <https://console.firebase.google.com>.
2. **Authentication → Sign-in method → Email/Password → Enable**.
3. **Firestore Database → Create database** (chọn production mode).
4. Firestore → tab **Rules** → dán nội dung file `firestore.rules` → **Publish**.
5. Đăng ký ứng dụng Android với package name `com.tdtu.studentmanagement`, tải file
   `google-services.json` về và thay thế file `app/google-services.json`.

Không cần tạo index: mọi truy vấn chỉ dùng một trường, Firestore tự đánh index cho các trường này.

## Dữ liệu mẫu

Thư mục `sample_data/` chứa các file để thử chức năng import. Kéo thả file vào cửa sổ máy ảo (file sẽ nằm trong thư mục *Downloads*).

| File | Cách dùng |
|---|---|
| `students_sample.csv` / `students_sample.xlsx` | Tab Students → ⋮ → *Import students* |
| `certificates_sample.csv` / `certificates_sample.xlsx` | Trang chi tiết sinh viên → ⋮ → *Import certificates* |

**Các cột của file sinh viên:** `StudentID, FullName, DOB, Gender, Email, Phone, Class, Faculty, GPA, Address`
(bắt buộc có StudentID và FullName; dòng có StudentID đã tồn tại sẽ cập nhật sinh viên đó thay vì thêm mới).
**Các cột của file chứng chỉ:** `Name, Issuer, IssueDate, ExpiryDate, Result` (bắt buộc có Name).
Ngày có thể ghi theo dạng `yyyy-MM-dd`, `dd/MM/yyyy` hoặc kiểu ngày của Excel. File CSV có thể ngăn cách bằng `,` hoặc `;`.

## Chức năng

| Nhóm | Chức năng |
|---|---|
| Tài khoản | Đăng nhập, đổi ảnh đại diện (mọi vai trò), xem danh sách người dùng, thêm người dùng (tên, tuổi, số điện thoại, vai trò, trạng thái Normal/Locked), sửa, xoá, xem lịch sử đăng nhập |
| Sinh viên | Danh sách thời gian thực, thêm, sửa, xoá, sắp xếp (theo tên, MSSV, GPA, ngày sinh, mới thêm), tìm kiếm theo từ khoá kết hợp lọc theo lớp / khoa / giới tính / khoảng GPA, trang chi tiết |
| Chứng chỉ | Xem danh sách, thêm, sửa, xoá (có nhãn còn hạn / hết hạn) |
| Nhập / Xuất | Nhập và xuất danh sách sinh viên, chứng chỉ bằng file **CSV** và **Excel (.xlsx)** |

### Phân quyền

| | Admin | Manager | Employee |
|---|:---:|:---:|:---:|
| Xem sinh viên và chứng chỉ | ✓ | ✓ | ✓ |
| Thêm / sửa / xoá sinh viên và chứng chỉ, nhập / xuất file | ✓ | ✓ | ✗ |
| Quản lý người dùng, xem lịch sử đăng nhập của mọi người | ✓ | ✗ | ✗ |
| Đổi ảnh đại diện, xem lịch sử đăng nhập của bản thân | ✓ | ✓ | ✓ |

Quyền được kiểm tra hai lớp: ứng dụng ẩn các nút không được phép, và `firestore.rules` từ chối các thao tác đó ngay trên máy chủ.

## Cấu trúc dữ liệu Firestore

```
users/{uid}                      email, name, age, phone, role, status, avatarBase64, createdAt
  └─ loginHistory/{id}           time, device, success, note
students/{id}                    studentId, fullName, dob, gender, email, phone,
                                 className, faculty, gpa, address, createdAt, updatedAt
  └─ certificates/{id}           name, issuer, issueDate, expiryDate, result, createdAt
```

## Ghi chú thiết kế

- **Thời gian thực:** mọi màn hình đều lắng nghe Firestore bằng `addSnapshotListener`, nên thay đổi trên một
  thiết bị sẽ xuất hiện ngay trên các thiết bị khác.
- **Tạo tài khoản mà admin không bị đăng xuất:** Firebase Auth tự đăng nhập vào mọi tài khoản vừa tạo,
  nên tài khoản mới được tạo trên một `FirebaseApp` phụ (hàm `UserRepository.createUser`).
- **Tài khoản bị khoá / bị xoá:** được kiểm tra lúc đăng nhập; ngoài ra MainActivity lắng nghe tài liệu của chính
  người dùng, nên tài khoản bị khoá hoặc bị xoá trong lúc đang dùng sẽ bị đăng xuất ngay lập tức.
- **Xoá người dùng** sẽ xoá hồ sơ trên Firestore và lịch sử đăng nhập; không còn hồ sơ thì tài khoản không đăng nhập
  được nữa. Việc xoá hẳn tài khoản Authentication của người khác cần Admin SDK (Cloud Functions, gói trả phí Blaze),
  nên email đã xoá không dùng lại được để tạo tài khoản mới.
- **Ảnh đại diện** được nén còn 320×320 JPEG và lưu dạng Base64 ngay trong tài liệu người dùng (khoảng 30 KB),
  vì Cloud Storage với project mới yêu cầu gói Blaze.
- **Tìm kiếm:** Firestore không hỗ trợ tìm kiếm toàn văn, nên tìm theo từ khoá và lọc nhiều tiêu chí được thực hiện
  trên danh sách thời gian thực (không phân biệt dấu: gõ "nguyen" vẫn tìm được "Nguyễn").
- **Sắp xếp:** MSSV, GPA, ngày sinh và "mới thêm" dùng `orderBy()` của Firestore. Riêng tên được sắp xếp lại trên
  thiết bị theo **thứ tự tiếng Việt** (theo tên trước, rồi họ và tên đệm; theo bảng chữ cái a < ă < â < … < đ …),
  vì Firestore so sánh chuỗi theo mã ký tự.
- **File Excel** được đọc và ghi bằng một bộ xử lý Office Open XML tự viết (`util/XlsxUtil.java`)
  thay vì thư viện Apache POI, vốn làm ứng dụng nặng thêm khoảng 10 MB.
- **Bất đồng bộ:** mọi thao tác với Firebase trả về `Task`, màn hình nhận kết quả bằng `addOnSuccessListener` /
  `addOnFailureListener` (chạy trên main thread). Các thao tác nhiều bước (đăng nhập, import, xoá kèm dữ liệu con)
  và việc đọc/ghi file chạy trên luồng nền qua `util/Background.java`, rồi cũng trả về một `Task`.

## Cấu trúc mã nguồn

```
app/src/main/java/com/tdtu/studentmanagement/
├── data/      AppUser, Student, Certificate, LoginRecord, Roles, UserStatus, Session,
│              SortOption, StudentFilter, ImportSummary, LoginException,
│              UserRepository, StudentRepository
├── util/      Background, UiUtil, TextUtil, DateUtil, ImageUtil, FileIO, FileFormat,
│              CsvUtil, XlsxUtil, StudentIO, CertificateIO, ParseResult, TableIndex
└── ui/        BaseActivity, LoginActivity, MainActivity
    ├── students/  StudentsFragment, StudentAdapter, StudentEditActivity,
    │              StudentDetailActivity, CertificateAdapter, CertificateDialog
    ├── users/     UsersFragment, UserAdapter, UserEditActivity,
    │              LoginHistoryActivity, LoginHistoryAdapter
    └── profile/   ProfileFragment
```

## Xử lý sự cố

| Lỗi | Cách khắc phục |
|---|---|
| Sync báo *Cannot find a Java installation matching Java 21* | Cài JDK 21; nếu vẫn lỗi, khai báo `org.gradle.java.installations.paths` trong `gradle.properties` (xem phần *Cách chạy*) |
| Sync báo *Gradle JVM version 25 is incompatible* | Settings → Build Tools → Gradle → Gradle JVM criteria → Version **21** |
| `File google-services.json is missing` | Đặt file vào thư mục `app/` (không phải thư mục gốc) |
| Đăng nhập báo *PERMISSION_DENIED* | Chưa áp dụng luật trong `firestore.rules` lên Firebase |
| Đăng nhập báo *CONFIGURATION_NOT_FOUND* | Chưa bật đăng nhập Email/Password trong Authentication |
| Không tạo được tài khoản admin | Kiểm tra kết nối Internet, rồi đóng và mở lại ứng dụng (ứng dụng sẽ thử lại cho đến khi thành công) |