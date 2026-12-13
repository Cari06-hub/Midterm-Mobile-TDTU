# Kịch bản video demo – Student Manager (503074, giữa kỳ)

- **Thời lượng:** khoảng 18 phút. Đề cho tối đa 20 phút; đoạn chờ hoặc gõ dài thì tua nhanh khi dựng.
- **Chất lượng:** tối thiểu 720p, có tiếng, giọng to và rõ.
- **Hai máy ảo:**
  - **Máy A = "Pixel 6 API 37.1"**, đăng nhập **Admin**.
  - **Máy B = "Pixel 6 (2) API 37.1"**, đăng nhập **Manager Hương**.
- **Ai làm phần nào:** theo Bảng A.5 của báo cáo.
  - Đề ghi video do *một thành viên* trình bày, nên một người có thể đọc toàn bộ lời thoại.
  - Nếu thầy cho phép, mỗi người đọc phần mình.
- **Cách đọc kịch bản:** dòng **▶** là thao tác trên màn hình; khối trích dẫn (>) là lời thoại.

---

## 0. Chuẩn bị trước khi quay (làm xong rồi mới bấm quay)

### 0.1 Tài khoản

| Tài khoản | Mật khẩu | Vai trò | Tình trạng |
|---|---|---|---|
| `admin@studentapp.com` | `admin123` | Admin | Có sẵn |
| `huong@studentapp.com` | (mật khẩu nhóm đã đặt) | Manager | Có sẵn, đang đăng nhập trên máy B |
| `sang@studentapp.com` | `123456` | Employee | **Tạo trước** trên máy A: tab Users → Add user, vai trò Employee |

Tài khoản `demo@studentapp.com` **chưa tạo**; sẽ tạo ngay trong video (Phần 4).

### 0.2 Dữ liệu sinh viên

- Danh sách hiện có 11 sinh viên. 10 người trùng MSSV với tệp `students_sample.xlsx` (52200001 → 52200010).
- Nếu giữ nguyên, khi nhập tệp app sẽ báo "New students: 0 / Updated: 10", không đẹp khi demo.
- Cách làm:
  1. Trên máy A, xóa 10 sinh viên mẫu: mở từng người → ⋮ → *Delete student*.
     - Xóa trong app để chứng chỉ của họ cũng bị xóa theo.
     - Mất khoảng 2 phút.
  2. Sửa "Khuu Tuan Anh" cho có dấu thành **"Khưu Tuấn Anh"**: mở → ⋮ → *Edit student*.
  3. Thêm 1–2 sinh viên bất kỳ để danh sách không trống trước khi nhập tệp.

### 0.3 Tệp mẫu

- Kéo các tệp `students_sample.xlsx`, `students_sample.csv`, `certificates_sample.xlsx` (ở thư mục gốc dự án) thả vào **cả hai** cửa sổ máy ảo.
- Tệp sẽ nằm trong **Downloads** của máy ảo.

### 0.4 Màn hình máy tính

- **Trình duyệt:**
  - Tab 1: Firebase Console → **Firestore Database → Data**.
  - Tab 2: Firebase Console → **Firestore Database → Rules**.
- **Báo cáo PDF** mở sẵn để chiếu các hình: 2.1, 2.2, 3.2, 3.3, 3.4, 3.9; các bảng 2.3, 2.4, 5.1.
- **Android Studio:**
  - Cửa sổ Running Devices hiện **2 tab máy**.
  - Để quay hai máy cùng lúc: bấm biểu tượng tách cửa sổ (⧉) ở tab Pixel 6 (2) để kéo nó ra cửa sổ riêng, rồi đặt hai máy cạnh nhau.
  - Đóng Logcat cho gọn.
- **OBS Studio:**
  - Canvas 1280×720 (hoặc 1920×1080), 30 fps, thu micro.
  - Tắt thông báo Windows (Focus assist).
- **Trước khi quay, kiểm tra:**
  - Hai máy đều có mạng.
  - Đăng nhập thử một lần.
  - Nếu gặp "Connection reset" thì bấm Login lại.

---

## 1. Mở đầu (0:00 – 1:00) · Hương

▶ Chiếu trang bìa báo cáo, rồi chuyển sang hai máy ảo đang mở app.

> "Xin chào thầy và các bạn. Nhóm em gồm ba thành viên: Huỳnh Ngọc Hương, Khưu Tuấn Anh và Thạch Minh Sang.
> Đề tài giữa kỳ môn Phát triển ứng dụng di động của nhóm là tìm hiểu Firebase Cloud Firestore, và áp dụng để xây dựng ứng dụng Android quản lý thông tin sinh viên theo thời gian thực, tên là Student Manager.
> Video gồm ba phần. Phần một, những gì nhóm tìm hiểu được về Firestore. Phần hai, thiết kế của ứng dụng. Phần ba, demo đầy đủ chức năng theo ba vai trò Admin, Manager và Employee.
> Trong video, máy bên trái đăng nhập tài khoản Admin, máy bên phải đăng nhập tài khoản Manager, để thầy thấy dữ liệu đồng bộ giữa hai thiết bị."

---

## 2. Tìm hiểu Firebase Cloud Firestore (1:00 – 6:30)

### 2.1 Firestore là gì, mô hình dữ liệu (1:00 – 3:00) · Anh

▶ Chiếu Hình 2.1.

> "Firebase là nền tảng Backend-as-a-Service của Google. Thay vì tự dựng và vận hành máy chủ, ứng dụng gọi thẳng các dịch vụ dựng sẵn qua SDK. Nhóm dùng hai dịch vụ: Firebase Authentication để đăng nhập bằng email và mật khẩu, và Cloud Firestore để lưu dữ liệu."

▶ Chuyển sang Firebase Console → Data.
1. Bấm collection `users`, mở một document.
2. Bấm collection `students`, mở một sinh viên.
3. Bấm subcollection `certificates` của sinh viên đó.

> "Firestore là cơ sở dữ liệu NoSQL hướng tài liệu. Dữ liệu được tổ chức thành các collection; mỗi collection chứa các document dạng khóa – giá trị, mỗi document tối đa 1 MB.
> Ứng dụng của nhóm có hai collection gốc. Collection `users` lưu hồ sơ tài khoản, gồm tên, tuổi, số điện thoại, vai trò, trạng thái và ảnh đại diện. Collection `students` lưu thông tin sinh viên.
> Mỗi sinh viên lại có một subcollection `certificates` chứa danh sách chứng chỉ.
> Khi thiết kế quan hệ một sinh viên – nhiều chứng chỉ, nhóm so sánh ba cách: lưu mảng ngay trong document sinh viên, tạo collection riêng có trường khóa ngoại, hoặc dùng subcollection. Nhóm chọn subcollection vì không bị giới hạn 1 MB của document cha, và truy vấn hay xóa chứng chỉ theo từng sinh viên rất đơn giản."

### 2.2 Đồng bộ thời gian thực (3:00 – 4:00) · Anh

▶ Chiếu Hình 2.2.

> "Điểm mạnh nhất của Firestore là snapshot listener. Client đăng ký lắng nghe một truy vấn. Firestore trả về kết quả ban đầu, sau đó mỗi khi dữ liệu thay đổi, máy chủ tự đẩy phần thay đổi xuống, ứng dụng không cần tải lại."

▶ Thao tác:
1. Trên Console, mở document của sinh viên "Khưu Tuấn Anh".
2. Sửa trường `fullName` thành "Khưu Tuấn Anh (Console)" → Update.
3. Quay sang hai máy: tên đổi ngay trên cả hai.
4. Sửa lại tên cũ.

> "Ví dụ em sửa tên sinh viên ngay trên Firebase Console. Thầy có thể thấy cả hai điện thoại cập nhật gần như tức thì mà không cần bấm làm mới. Tất cả màn hình hiển thị dữ liệu trong ứng dụng đều dùng cơ chế listener này."

### 2.3 Truy vấn, giới hạn và cách khắc phục (4:00 – 5:00) · Anh

▶ Chiếu Bảng 2.3 và Bảng 2.4.

> "Firestore cũng có những giới hạn mà nhóm phải xử lý.
> Thứ nhất, Firestore không hỗ trợ tìm kiếm toàn văn. Thứ hai, chuỗi được so sánh theo mã Unicode, nên sắp xếp tên tiếng Việt có dấu sẽ sai thứ tự. Thứ ba, mỗi tổ hợp lọc kèm sắp xếp cần một chỉ mục kết hợp riêng.
> Nhóm khắc phục bằng cách: lọc và tìm kiếm phía client trên dữ liệu listener đã tải về; dùng Collator với ngôn ngữ tiếng Việt để sắp xếp tên; và nén ảnh đại diện xuống khoảng 20 đến 40 KB để lưu gọn trong document.
> Khi so sánh với Realtime Database và cơ sở dữ liệu SQL truyền thống, nhóm thấy Firestore phù hợp nhất với yêu cầu đồng bộ thời gian thực có phân quyền của đề bài."

### 2.4 Security Rules và bảo mật hai lớp (5:00 – 6:30) · Hương

▶ Chiếu Hình 3.2, rồi chuyển sang tab **Rules** trên Console.

> "Ứng dụng di động có thể bị dịch ngược và sửa đổi, nên chỉ ẩn nút trên giao diện là chưa đủ an toàn. Nhóm kiểm soát quyền ở hai lớp.
> Lớp thứ nhất ở client: lớp Session đọc vai trò của người dùng và quyết định hiện hay ẩn chức năng.
> Lớp thứ hai ở máy chủ: Security Rules của Firestore kiểm tra từng yêu cầu đọc ghi."

▶ Rê chuột theo từng khối rule tương ứng khi nói.

> "Cụ thể: chỉ Admin được tạo, sửa, xóa tài khoản trong collection `users`. Người dùng khác chỉ được sửa đúng một trường là `avatarBase64`, tức ảnh đại diện của chính mình.
> Admin và Manager được ghi `students` và `certificates`; Employee chỉ được đọc.
> Ngoài ra, hàm `isActive` chặn mọi tài khoản đang ở trạng thái Locked.
> Như vậy, kể cả khi ai đó sửa ứng dụng để hiện nút, máy chủ vẫn từ chối yêu cầu."

---

## 3. Thiết kế ứng dụng (6:30 – 8:00) · Sang

▶ Chiếu Hình 3.3, rồi Hình 3.4. Có thể lướt cây thư mục `app/src/main/java/com/tdtu/studentmanagement` trong Android Studio.

> "Ứng dụng được viết bằng Java, theo kiến trúc ba tầng.
> Tầng giao diện nằm trong gói `ui`, gồm các Activity và Fragment như màn hình đăng nhập, danh sách sinh viên, quản lý người dùng và hồ sơ cá nhân.
> Tầng dữ liệu nằm trong gói `data`, gồm các lớp model và hai repository là UserRepository và StudentRepository. Đây là nơi duy nhất gọi Firebase.
> Gói `util` chứa các tiện ích như đọc ghi CSV, Excel và xử lý ảnh.
> Nhờ tách tầng như vậy, giao diện không phụ thuộc trực tiếp vào Firebase, dễ bảo trì và dễ thay đổi."

---

## 4. Demo quản lý tài khoản (8:00 – 11:00) · Hương

**Máy A đăng nhập Admin.** Muốn cho thấy màn hình đăng nhập thì đăng xuất trước rồi quay cảnh đăng nhập.

**Bước 1 – Đăng nhập Admin.** ▶ Gõ `admin@studentapp.com` / `admin123` → Login.

> "Đầu tiên là màn hình đăng nhập. Ứng dụng không có chức năng tự đăng ký; tài khoản Admin được tích hợp sẵn, ứng dụng tự tạo ở lần chạy đầu tiên. Các tài khoản khác đều do Admin cấp."

▶ Vào màn hình chính, chỉ vào thanh dưới.

> "Admin thấy đủ ba tab: Students, Users và Profile."

**Bước 2 – Tab Users.** ▶ Bấm tab Users, lướt danh sách.

> "Tab Users liệt kê toàn bộ tài khoản, kèm vai trò và trạng thái Normal hoặc Locked. Danh sách này cũng cập nhật theo thời gian thực."

**Bước 3 – Tạo tài khoản.** ▶ Bấm **Add user**, nhập:

| Trường | Giá trị |
|---|---|
| Email | `demo@studentapp.com` |
| Mật khẩu | `123456` |
| Tên | Demo User |
| Tuổi | 20 |
| Số điện thoại | 0900000000 |
| Vai trò | Employee |
| Trạng thái | Normal |

Sau đó bấm **Save**.

> "Admin tạo tài khoản mới cho nhân viên. Có một vấn đề kỹ thuật: nếu gọi hàm tạo tài khoản của Firebase Authentication bình thường, Firebase sẽ tự đăng nhập luôn vào tài khoản mới và đẩy Admin ra ngoài. Nhóm giải quyết bằng một phiên Firebase phụ, gọi là Secondary FirebaseApp, chỉ dùng để tạo tài khoản. Nhờ vậy Admin vẫn giữ nguyên phiên đăng nhập, như sơ đồ ở Hình 3.9."

**Bước 4 – Sửa tài khoản.** ▶ Mở `demo@studentapp.com` → đổi số điện thoại → Save.

> "Admin có thể sửa thông tin, đổi vai trò hoặc trạng thái của tài khoản."

**Bước 5 – Khóa tài khoản theo thời gian thực (cảnh nhấn).** ▶ Thao tác:
1. Trên **máy B**: Profile → **Log out**.
2. Vẫn trên máy B: đăng nhập `demo@studentapp.com` / `123456`, vào được danh sách sinh viên.
3. Trên **máy A**: sửa tài khoản demo, đổi Status sang **Locked** → Save.
4. Quay **máy B**: app tự đăng xuất và báo *"Your account has been locked by the administrator."*

> "Bây giờ em đăng nhập tài khoản demo trên máy bên phải. Bên máy Admin, em khóa tài khoản này.
> Thầy thấy máy bên phải lập tức bị đăng xuất và hiện thông báo tài khoản đã bị khóa. Ứng dụng lắng nghe document của chính người dùng, nên khi Admin khóa thì thiết bị kia phản ứng ngay, không phải đợi đăng nhập lại."

▶ Trên máy B, thử đăng nhập lại `demo@studentapp.com`. App báo *"Your account is locked. Please contact the administrator."*

> "Đăng nhập lại cũng bị chặn."

**Bước 6 – Lịch sử đăng nhập.** ▶ Trên máy A, ở tab Users, bấm ⋮ trên dòng `demo@studentapp.com` → **Login history**.

> "Mỗi lần đăng nhập đều được ghi lại, gồm thời gian, tên thiết bị và kết quả. Thầy thấy lần đăng nhập thành công lúc nãy, và lần bị chặn với ghi chú *Blocked: account is locked*."

**Bước 7 – Xóa tài khoản.** ▶ Quay lại Users, bấm ⋮ trên dòng demo → **Delete user** → xác nhận.

> "Admin xóa tài khoản demo. Riêng tài khoản Admin thì không có lựa chọn xóa, và vai trò cũng như trạng thái của Admin tích hợp không đổi được, nên hệ thống luôn còn ít nhất một Admin."

▶ Trên **máy B**: đăng nhập lại `huong@studentapp.com` (Manager) để dùng cho phần sau.

---

## 5. Demo nhập dữ liệu sinh viên (11:00 – 12:30) · Sang

**Máy A (Admin).** Làm phần nhập trước để danh sách có đủ dữ liệu cho phần tìm kiếm và sắp xếp.

▶ Thao tác:
1. Tab Students → ⋮ → **Import students (CSV / Excel)** → Downloads → `students_sample.xlsx`.
2. Hộp thoại **Import completed** hiện "New students: 10, Updated (same Student ID): 0".
3. Chỉ sang **máy B**: 10 sinh viên cũng vừa hiện ra.

> "Thay vì nhập tay từng người, Admin và Manager có thể nhập hàng loạt từ tệp CSV hoặc Excel. Em chọn tệp Excel gồm mười sinh viên.
> Kết quả: thêm mới mười sinh viên. Máy bên phải cũng hiện đủ mười người ngay lập tức.
> Một vài điểm về phần nhập. Ứng dụng nhận diện định dạng bằng hai byte đầu của tệp chứ không tin phần mở rộng. Ứng dụng hiểu tiêu đề cột bằng cả tiếng Anh lẫn tiếng Việt, ví dụ Student ID hay MSSV, Full name hay Họ tên. Nếu MSSV đã tồn tại, ứng dụng cập nhật sinh viên đó thay vì tạo bản trùng.
> Phần đọc ghi Excel do nhóm tự viết theo chuẩn Office Open XML, không dùng thư viện Apache POI, vì thư viện đó làm tệp APK nặng thêm khoảng 10 MB."

▶ (Tùy chọn, tua nhanh) Nhập tiếp `students_sample.csv`. Kết quả "New students: 0, Updated: 10".

> "Nhập lại cùng dữ liệu bằng tệp CSV: không có bản ghi trùng, mười sinh viên chỉ được cập nhật."

---

## 6. Demo quản lý sinh viên và chứng chỉ (12:30 – 15:30) · Anh

**Máy A: Admin. Máy B: Manager Hương.**

**Bước 1 – Giới thiệu màn hình.** ▶ Trên máy A, tab Students.

> "Màn hình danh sách sinh viên gồm ô tìm kiếm, các bộ lọc theo lớp, khoa, giới tính, GPA, và dòng Sorted by để chọn cách sắp xếp. Danh sách được nhóm theo chữ cái đầu của tên."

**Bước 2 – Tìm kiếm không dấu.** ▶ Gõ `nguyen`, kết quả ra "Nguyễn Văn An". Xóa, gõ `52200002`, rồi gõ `22050202`.

> "Tìm kiếm không phân biệt dấu: em gõ 'nguyen' không dấu vẫn ra 'Nguyễn'. Có thể tìm theo mã số sinh viên, tên, email, số điện thoại hoặc lớp."

**Bước 3 – Lọc.** ▶ Xóa ô tìm kiếm, rồi:
1. Bấm chip **Gender** → Female.
2. Bấm chip **GPA** → nhập khoảng 3.5 – 4.0.
3. Xóa bộ lọc sau khi xem.

> "Các bộ lọc kết hợp được với nhau. Ví dụ lọc sinh viên nữ có GPA từ 3,5 đến 4. Số kết quả ở góc phải cập nhật theo."

**Bước 4 – Sắp xếp.** ▶ Bấm **Sorted by** để mở danh sách lựa chọn → chọn **GPA (high → low)**, rồi chọn lại **Name (A → Z)**.

> "Ứng dụng có chín cách sắp xếp: theo tên A đến Z và ngược lại, theo mã số tăng và giảm, theo GPA cao xuống thấp và thấp lên cao, theo ngày sinh cũ nhất hoặc mới nhất trước, và theo sinh viên mới thêm gần nhất. Sắp xếp tên dùng Collator tiếng Việt, nên các tên có dấu như 'Đặng' hay 'Ánh' nằm đúng vị trí trong bảng chữ cái."

**Bước 5 – Thêm sinh viên trên máy B, đồng bộ sang máy A (cảnh nhấn).** ▶ Đặt hai máy cạnh nhau. Trên **máy B**, bấm **Add student** và nhập:

| Trường | Giá trị |
|---|---|
| MSSV | 52400999 |
| Họ tên | Phạm Demo Realtime |
| Ngày sinh | (chọn bất kỳ) |
| Giới tính | (chọn bất kỳ) |
| Email | (bất kỳ) |
| Số điện thoại | (bất kỳ) |
| Lớp | 24050201 |
| Khoa | Information Technology |
| GPA | 3.60 |

Bấm Save, rồi chỉ sang **máy A**.

> "Bây giờ Manager ở máy bên phải thêm một sinh viên mới. Ngay khi bấm lưu, sinh viên này xuất hiện trên máy Admin bên trái, đúng vị trí theo thứ tự tên, và số lượng sinh viên tăng lên. Đây chính là snapshot listener của Firestore đang hoạt động."

**Bước 6 – Xem chi tiết.** ▶ Trên cả hai máy, mở "Phạm Demo Realtime".

> "Màn hình chi tiết hiện đầy đủ thông tin sinh viên và danh sách chứng chỉ."

**Bước 7 – Quản lý chứng chỉ.** ▶ Trên **máy A**:
1. Bấm nút **Add** cạnh mục *Certificates*. Nhập tên IELTS Academic, nơi cấp British Council, kết quả 7.0 → Save. Máy B hiện chứng chỉ ngay.
2. Bấm ⋮ trên dòng chứng chỉ → **Edit certificate** → đổi kết quả thành 7.5 → Save.
3. Bấm ⋮ → **Delete certificate** → xác nhận.

> "Mỗi sinh viên có danh sách chứng chỉ riêng, lưu trong subcollection. Em thêm chứng chỉ IELTS, sửa điểm, rồi xóa. Máy bên phải cũng thấy thay đổi ngay."

**Bước 8 – Sửa và xóa sinh viên.** ▶ Thao tác:
1. ⋮ ở góc trên → **Edit student** → đổi GPA thành 3.75 → Save. Máy B cập nhật theo.
2. ⋮ → **Delete student** → xác nhận. Sinh viên biến mất trên cả hai máy.

> "Sửa thông tin thì cả hai máy cập nhật theo. Khi xóa sinh viên, ứng dụng xóa luôn các chứng chỉ trong subcollection bằng ghi theo lô, vì Firestore không tự xóa subcollection khi xóa document cha."

---

## 7. Nhập/xuất chứng chỉ, xuất sinh viên, hồ sơ và vai trò Employee (15:30 – 17:30) · Sang

**Máy A (Admin).**

**Bước 1 – Xuất sinh viên.** ▶ Thao tác:
1. Tab Students → ⋮ → **Export students (CSV / Excel)** → chọn CSV → lưu vào Downloads.
2. (Tùy chọn) Lấy tệp ra máy tính qua Device Explorer, mở bằng Excel.

> "Dữ liệu có thể xuất ra CSV hoặc Excel. Tệp CSV có ghi BOM UTF-8, nên mở bằng Excel vẫn hiển thị đúng dấu tiếng Việt."

**Bước 2 – Nhập và xuất chứng chỉ.** ▶ Thao tác:
1. Mở sinh viên "Nguyễn Văn An" → ⋮ → **Import certificates (CSV / Excel)** → `certificates_sample.xlsx`. Hiện "Import completed", danh sách có thêm 5 chứng chỉ.
2. ⋮ → **Export certificates (CSV / Excel)**.

> "Chứng chỉ cũng được nhập xuất theo từng sinh viên. Em nhập năm chứng chỉ mẫu như IELTS, TOEIC, MOS, rồi xuất ngược ra tệp."

**Bước 3 – Ảnh đại diện.** ▶ Thao tác:
1. Tab Profile → **Change profile picture** → chọn một ảnh trong máy ảo.
2. Ảnh đổi ngay.
3. Mở Console → `users` → document admin, chỉ trường `avatarBase64`.

> "Mỗi người dùng tự đổi được ảnh đại diện. Ảnh được nén còn 320 nhân 320 điểm ảnh, mã hóa Base64 và lưu thẳng vào document người dùng. Cách này không cần Cloud Storage, vì dịch vụ đó yêu cầu gói trả phí."

**Bước 4 – Vai trò Employee.** ▶ Trên **máy B**: Profile → Log out → đăng nhập `sang@studentapp.com`. Lần lượt chỉ vào:
1. Thanh dưới chỉ có **Students** và **Profile**, không có tab Users.
2. Không có nút **Add student**. Menu ⋮ không có Import/Export.
3. Dòng phụ đề ghi "… students · updated in realtime · **view only**".
4. Mở một sinh viên: không có nút Add chứng chỉ, không có menu sửa/xóa.
5. Tab Profile: có ghi chú *"You can view students and their certificates but cannot change them…"*; vẫn có **Change profile picture** và **My login history**.

> "Cuối cùng là vai trò Employee. Nhân viên chỉ được xem: không có tab quản lý người dùng, không có nút thêm sinh viên, không nhập xuất được, và màn hình chi tiết không có nút sửa xóa. Phụ đề ghi rõ 'view only'.
> Nhân viên vẫn đổi được ảnh đại diện và xem lịch sử đăng nhập của chính mình.
> Như đã trình bày, ngay cả khi ứng dụng bị sửa để hiện các nút này, Security Rules trên máy chủ vẫn từ chối mọi thao tác ghi của Employee."

---

## 8. Kết luận (17:30 – 18:30) · Sang

▶ Chiếu Bảng 5.1 trong báo cáo.

> "Tóm lại, qua đề tài này nhóm đã tìm hiểu mô hình dữ liệu collection – document, cơ chế đồng bộ thời gian thực bằng snapshot listener, truy vấn và chỉ mục, Security Rules và các giới hạn của Firestore.
> Nhóm cũng hoàn thành ứng dụng Student Manager đáp ứng đủ yêu cầu đề: ba vai trò với phân quyền ở cả client và máy chủ; dữ liệu đồng bộ tức thì trên mọi màn hình và mọi thiết bị; tìm kiếm tiếng Việt không dấu, lọc và chín cách sắp xếp; nhập xuất CSV và Excel; ảnh đại diện; và lịch sử đăng nhập. Tất cả chạy trên gói Firebase miễn phí.
> Hạn chế hiện tại là tìm kiếm phía client chỉ phù hợp quy mô vài nghìn sinh viên. Hướng phát triển là phân trang dữ liệu và tích hợp dịch vụ tìm kiếm chuyên dụng.
> Nhóm em xin cảm ơn thầy và các bạn đã theo dõi."

---

## Mẹo khi quay

- **Quay từng phần thành từng đoạn**, rồi ghép lại bằng CapCut hoặc Clipchamp. Quay hỏng đoạn nào chỉ cần quay lại đoạn đó.
- **Ở các cảnh đồng bộ**, luôn để hai máy cùng hiện trong khung hình trước khi bấm Save.
- **Nói chậm**, ngừng một nhịp sau mỗi thao tác để người xem kịp nhìn kết quả.
- **Khi máy ảo lỗi mạng:**
  - Nếu gặp "Connection reset" khi đăng nhập, bấm Login lại rồi cắt đoạn lỗi khi dựng.
  - Nếu mạng chập chờn nhiều lần: Device Manager → ⋮ → **Cold Boot Now**.
- **Che mật khẩu:** không để lộ mật khẩu thật của tài khoản cá nhân, hoặc làm mờ khi dựng.
- **Xem lại toàn bộ trước khi nộp:**
  - đủ tiếng;
  - dưới 20 phút;
  - không lộ thông báo riêng tư của máy tính.
