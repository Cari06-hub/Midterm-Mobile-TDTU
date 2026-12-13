# Kịch bản video demo – Student Manager (503074, giữa kỳ)

- **Thời lượng mục tiêu:** khoảng 18 phút. Đề cho tối đa 20 phút; đoạn chờ build hay gõ dài thì tua nhanh.
- **Chất lượng:** tối thiểu 720p, có tiếng, giọng to và rõ.
- **Ai làm phần nào:** cột "Phụ trách" lấy theo Bảng A.5 của báo cáo. Người phụ trách chuẩn bị và quay màn hình phần của mình.
- **Người đọc lời:** đề ghi video do *một thành viên* trình bày, nên có thể để một người đọc toàn bộ lời thoại. Nếu thầy cho phép, mỗi người đọc phần mình.

---

## 0. Chuẩn bị trước khi quay

| Việc | Ghi chú |
|---|---|
| 2 máy ảo chạy app: **A (Pixel 7)** và **B** | Đặt cạnh nhau trên màn hình để quay cảnh đồng bộ. Cách cài app lên cả hai máy: Run → Select Multiple Devices. |
| Tài khoản | `admin@studentapp.com / admin123`, `huong@studentapp.com / 123456` (Manager), `sang@studentapp.com / 123456` (Employee). Cần tạo sẵn Manager và Employee trước khi quay. |
| Tệp mẫu | Kéo `students_sample.xlsx`, `students_sample.csv` và `certificates_sample.xlsx` vào cửa sổ máy ảo, tệp sẽ nằm trong Downloads. |
| Firebase Console | Mở sẵn tab **Firestore Database → Data** và tab **Rules**. |
| Báo cáo PDF | Mở sẵn các hình: 2.1 (mô hình dữ liệu), 2.2 (realtime), 3.2 (bảo mật hai lớp), 3.3 (kiến trúc), 3.4 (sơ đồ gói), 3.9 (tạo tài khoản). |
| Phần mềm quay | OBS Studio: Canvas 1280×720 trở lên, 30 fps, thu micro. Tắt thông báo máy tính. |
| Dữ liệu | Để danh sách gọn khoảng 5–10 sinh viên. **Xóa các sinh viên có MSSV trùng với tệp `students_sample.xlsx`.** App cập nhật sinh viên trùng MSSV thay vì thêm mới; nếu không xóa, kết quả nhập sẽ là "Updated" thay vì "New students: 10". |

---

## 1. Mở đầu (0:00 – 1:00) · Phụ trách: Hương

**Màn hình:** trang bìa báo cáo, sau đó màn hình đăng nhập của app.

> "Xin chào thầy và các bạn. Nhóm em gồm Huỳnh Ngọc Hương, Khưu Tuấn Anh và Thạch Minh Sang. Đề tài giữa kỳ môn Phát triển ứng dụng di động của nhóm là tìm hiểu Firebase Cloud Firestore và xây dựng ứng dụng Android quản lý thông tin sinh viên theo thời gian thực, tên là Student Manager.
> Video gồm ba phần: thứ nhất, những gì nhóm tìm hiểu về Firestore; thứ hai, thiết kế của ứng dụng; thứ ba, demo đầy đủ các chức năng theo ba vai trò Admin, Manager và Employee."

---

## 2. Tìm hiểu Firebase Cloud Firestore (1:00 – 6:30)

### 2.1 Firestore là gì, mô hình dữ liệu (1:00 – 3:00) · Phụ trách: Anh

**Màn hình:** Hình 2.1, rồi chuyển sang Firebase Console → Data. Mở lần lượt `users`, `students`, một document sinh viên và subcollection `certificates`.

> "Firebase là nền tảng Backend-as-a-Service của Google: thay vì tự dựng máy chủ, ứng dụng gọi thẳng các dịch vụ dựng sẵn. Nhóm dùng hai dịch vụ: Firebase Authentication để đăng nhập và Cloud Firestore để lưu dữ liệu.
> Firestore là cơ sở dữ liệu NoSQL hướng tài liệu. Dữ liệu chia thành collection, mỗi collection chứa các document dạng khóa – giá trị, mỗi document tối đa 1 MB. Như trên Console, collection `students` chứa các document sinh viên, và mỗi sinh viên có một subcollection `certificates` chứa chứng chỉ.
> Nhóm đã so sánh ba cách lưu quan hệ một – nhiều: mảng trong document cha, collection riêng có khóa ngoại, và subcollection. Nhóm chọn subcollection vì không bị giới hạn 1 MB và xóa, truy vấn theo từng sinh viên đơn giản."

### 2.2 Đồng bộ thời gian thực (3:00 – 4:00) · Phụ trách: Anh

**Màn hình:** Hình 2.2. Sửa tên một sinh viên ngay trên Firebase Console và để thấy app trên máy A tự đổi theo.

> "Điểm mạnh nhất của Firestore là snapshot listener. Client đăng ký lắng nghe một truy vấn; Firestore gửi kết quả ban đầu, sau đó tự đẩy mọi thay đổi xuống mà app không cần tải lại. Ví dụ em sửa tên sinh viên ngay trên Console, app trên điện thoại cập nhật gần như tức thì. Tất cả màn hình hiển thị dữ liệu trong app đều dùng listener."

### 2.3 Truy vấn, giới hạn và cách khắc phục (4:00 – 5:00) · Phụ trách: Anh

**Màn hình:** Bảng 2.3 và Bảng 2.4 trong báo cáo.

> "Firestore cũng có giới hạn: không tìm kiếm toàn văn, so sánh chuỗi theo mã Unicode nên sắp xếp tên tiếng Việt bị sai, và mỗi tổ hợp lọc – sắp xếp cần chỉ mục kết hợp. Nhóm khắc phục bằng cách lọc và tìm kiếm phía client trên dữ liệu listener đã tải, dùng Collator tiếng Việt để sắp xếp, và nén ảnh đại diện còn 20 đến 40 KB để nằm gọn trong document. So với Realtime Database và SQL, Firestore phù hợp nhất cho yêu cầu đồng bộ thời gian thực có phân quyền của đề."

### 2.4 Security Rules và bảo mật hai lớp (5:00 – 6:30) · Phụ trách: Hương

**Màn hình:** Hình 3.2, rồi tab **Rules** trên Console (hoặc tệp `firestore.rules`).

> "Vì ứng dụng di động có thể bị dịch ngược, chỉ ẩn nút trên giao diện là chưa đủ. Nhóm kiểm soát quyền ở hai lớp. Ở client, lớp Session quyết định hiện hay ẩn chức năng. Ở máy chủ, Security Rules kiểm tra từng yêu cầu đọc ghi. Chỉ Admin được tạo, sửa, xóa tài khoản trong `users`; người dùng khác chỉ được sửa đúng trường `avatarBase64`, tức ảnh đại diện của chính mình. Admin và Manager được ghi `students` và `certificates`; Employee chỉ được đọc. Ngoài ra, tài khoản có trạng thái Locked thì bị từ chối đọc toàn bộ dữ liệu sinh viên. Dù client bị sửa thì máy chủ vẫn từ chối."

---

## 3. Thiết kế ứng dụng (6:30 – 8:00) · Phụ trách: Sang

**Màn hình:** Hình 3.3 (kiến trúc ba tầng), rồi Hình 3.4 (sơ đồ gói), có thể lướt qua cây thư mục trong Android Studio.

> "Ứng dụng viết bằng Java, chia ba tầng. Tầng giao diện gồm các Activity và Fragment trong gói `ui`. Tầng dữ liệu trong gói `data`, gồm các model và hai repository là UserRepository, StudentRepository; đây là nơi duy nhất gọi Firebase. Gói `util` chứa các tiện ích như đọc ghi CSV, Excel và xử lý ảnh. Nhờ đó giao diện không phụ thuộc trực tiếp vào Firebase."

---

## 4. Demo quản lý tài khoản (8:00 – 11:00) · Phụ trách: Hương

**Máy A, đăng nhập Admin.**

1. **Đăng nhập** `admin@studentapp.com`. Màn hình chính có 3 tab: Students, Users, Profile.
   > "Tài khoản Admin được tích hợp sẵn, ứng dụng tự tạo ở lần chạy đầu; người dùng không tự đăng ký được."
2. **Tab Users:** xem danh sách người dùng, vai trò và trạng thái.
3. **Add user:** tạo tài khoản thử, ví dụ `demo@studentapp.com`, điền tên, tuổi, số điện thoại, vai trò Employee, trạng thái Normal, rồi bấm Save.
   > "Khi Admin tạo tài khoản, nhóm dùng một phiên Firebase phụ (Secondary FirebaseApp), nên Admin vẫn giữ phiên đăng nhập của mình (Hình 3.9)."
4. **Sửa thông tin** tài khoản vừa tạo, ví dụ đổi số điện thoại.
5. **Khóa tài khoản:** đổi Status sang Locked. Trên **máy B**, thử đăng nhập bằng tài khoản đó; app báo tài khoản bị khóa.
6. **Lịch sử đăng nhập:** ở tab Users, bấm ⋮ trên dòng tài khoản vừa thử → *Login history*. Danh sách có lần đăng nhập bị chặn, ghi chú *Blocked: account is locked*, kèm thời gian và tên thiết bị.
7. **Xóa tài khoản** demo: bấm ⋮ → *Delete user*.
   > "Tài khoản Admin không có lựa chọn xóa; với tài khoản Admin tích hợp, vai trò và trạng thái cũng không đổi được, nên không thể bị khóa."

---

## 5. Demo quản lý sinh viên và chứng chỉ (11:00 – 14:30) · Phụ trách: Anh

**Máy A Admin, máy B đăng nhập Manager `huong@studentapp.com`.**

1. **Tab Students:** danh sách có ô tìm kiếm, chip lọc, dòng "Sorted by".
2. **Tìm kiếm** gõ `nguyen`, kết quả vẫn ra "Nguyễn…".
   > "Tìm kiếm không phân biệt dấu, theo MSSV, tên, email, số điện thoại hoặc lớp."
3. **Lọc** bằng hộp thoại lọc: kết hợp lớp, khoa, giới tính và khoảng GPA (GPA from – GPA to). **Sắp xếp** bằng menu *Sorted by*. Có 9 lựa chọn: tên A→Z và Z→A; MSSV tăng và giảm; GPA cao→thấp và thấp→cao; ngày sinh cũ nhất trước và mới nhất trước; *Recently added*.
4. **Cảnh đồng bộ hai máy (điểm nhấn):** trên **máy B (Manager)** bấm **Add student** và thêm một sinh viên có tên dễ nhận ra. Quay cả hai màn hình: sinh viên hiện ngay trên **máy A** mà không cần tải lại.
   > "Đây chính là cơ chế snapshot listener: thay đổi ở thiết bị này được Firestore đẩy sang thiết bị kia gần như tức thì."
5. **Chi tiết sinh viên:** mở sinh viên vừa thêm để xem đủ thông tin.
6. **Chứng chỉ:** thêm một chứng chỉ (ví dụ IELTS, điểm 7.0), sửa rồi xóa.
7. **Edit student** đổi lớp hoặc GPA. **Delete student** xóa sinh viên thử; danh sách trên cả hai máy cập nhật.

---

## 6. Demo nhập/xuất dữ liệu và hồ sơ cá nhân (14:30 – 17:30) · Phụ trách: Sang

**Máy A (Admin hoặc Manager).**

1. **Nhập sinh viên:** tab Students → ⋮ → *Import students (CSV / Excel)* → chọn `students_sample.xlsx` trong Downloads. Hộp thoại *Import completed* hiện "New students: 10" và "Updated (same Student ID): 0".
   > "App nhận diện định dạng bằng hai byte đầu của tệp chứ không tin phần mở rộng, và hiểu tiêu đề cột tiếng Anh lẫn tiếng Việt, ví dụ Student ID hay MSSV, Full name hay Họ tên. Nếu MSSV đã có thì app cập nhật sinh viên đó thay vì tạo trùng. Phần đọc ghi Excel do nhóm tự viết dựa trên chuẩn Office Open XML, thay cho thư viện Apache POI vốn làm APK nặng thêm khoảng 10 MB."
2. **Xuất sinh viên:** ⋮ → *Export students (CSV / Excel)* → chọn CSV, rồi mở tệp trên máy tính bằng Excel; tiếng Việt hiển thị đúng dấu vì tệp CSV có ghi BOM UTF-8.
3. **Nhập/xuất chứng chỉ:** vào chi tiết một sinh viên → ⋮ → *Import certificates* chọn `certificates_sample.xlsx`, sau đó *Export certificates*.
4. **Hồ sơ cá nhân:** tab Profile → *Change profile picture*, chọn một ảnh. Ảnh đổi ngay; trên Console thấy trường `avatarBase64` cập nhật.
   > "Ảnh được nén còn 320×320 và mã hóa Base64, lưu thẳng trong document người dùng, nên không cần dịch vụ Cloud Storage trả phí."
5. **Vai trò Employee:** đăng xuất, đăng nhập `sang@studentapp.com`:
   - không có tab Users, không có nút thêm sinh viên, menu ⋮ không có Import/Export;
   - dòng phụ đề danh sách ghi "… · view only"; tab Profile có thông báo *You can view students and their certificates but cannot change them…*;
   - vào chi tiết sinh viên không có menu sửa, xóa;
   - vẫn đổi được ảnh đại diện và xem *My login history*.

---

## 7. Kết luận (17:30 – 18:30) · Phụ trách: Sang

**Màn hình:** Bảng 5.1 trong báo cáo.

> "Tóm lại, nhóm đã tìm hiểu mô hình dữ liệu, cơ chế đồng bộ thời gian thực, chỉ mục, Security Rules và các giới hạn của Firestore, đồng thời hoàn thành ứng dụng đáp ứng đủ yêu cầu của đề: ba vai trò với phân quyền ở cả client và máy chủ, dữ liệu đồng bộ tức thì trên mọi màn hình, tìm kiếm tiếng Việt không dấu, nhập xuất CSV và Excel, và ảnh đại diện trên gói Firebase miễn phí.
> Hạn chế hiện tại là tìm kiếm phía client chỉ phù hợp quy mô vài nghìn sinh viên; hướng phát triển là phân trang và dùng dịch vụ tìm kiếm chuyên dụng. Cảm ơn thầy và các bạn đã theo dõi."

---

## Mẹo khi quay

- Quay theo từng phần rồi ghép lại; tua nhanh đoạn chờ build hoặc gõ nhiều chữ.
- Phóng to vùng màn hình máy ảo khi thao tác nhỏ (OBS: Zoom, hoặc khi dựng).
- Nói chậm, nghỉ một nhịp sau mỗi thao tác để người xem kịp nhìn kết quả.
- Xem lại toàn bộ trước khi nộp: đủ tiếng, không lộ mật khẩu cá nhân hay thông báo riêng tư trên máy tính.
