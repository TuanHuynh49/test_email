# Kịch Bản Lời Thoại Cho AI Đọc (Voiceover Script)

> **Mẹo dùng cho AI đọc (Vbee, ElevenLabs, CapCut, Google TTS):**
> Chỉ cần copy từng đoạn văn bản thuần bên dưới mỗi tiêu đề và dán vào công cụ đọc giọng nói. Các câu đã được ngắt nhịp ngắn, tự nhiên, tránh ký tự đặc biệt để AI đọc mượt nhất.

---

## Phần 0: Mở đầu & Lý do hay bị lỗi khi deploy lên Render

Xin chào các bạn. Trong video này, mình sẽ hướng dẫn các bạn cách tích hợp chức năng gửi email xác nhận vào một ứng dụng Java Web theo mô hình MVC, và quan trọng nhất là cách deploy lên Render bản miễn phí sao cho vẫn gửi email thành công.

Trước khi bắt đầu, có một lỗi rất phổ biến mà hầu như sinh viên nào cũng gặp. Đó là khi dùng thư viện Jakarta Mail kết nối với Gmail SMTP qua cổng 587 hoặc 465, chạy ở máy cá nhân thì gửi mail bình thường, nhưng khi đưa lên Render gói miễn phí thì ứng dụng bị treo rồi báo lỗi quá thời gian kết nối.

Lý do là vì Render gói miễn phí chặn toàn bộ các cổng SMTP là 25, 465 và 587 để chống spam.

Cách khắc phục rất đơn giản. Thay vì dùng SMTP, chúng ta sẽ gửi email thông qua HTTP API qua cổng HTTPS 443 bằng dịch vụ Brevo. Brevo cho phép gửi miễn phí 300 email mỗi ngày, dùng trực tiếp Gmail cá nhân làm người gửi, không cần bật bảo mật hai lớp, không cần tạo mật khẩu ứng dụng, và cũng không cần mua tên miền riêng. Đồng thời, vì dự án dùng Java 17, chúng ta dùng luôn HttpClient có sẵn trong Java mà không cần cài thêm Jakarta Mail.

Hiện tại trên màn hình là dự án web form MVC đã làm sẵn gồm Model, View và Controller. Khi bấm gửi ngay bây giờ, hệ thống sẽ báo chưa tích hợp chức năng gửi email. Bây giờ chúng ta sẽ làm từng bước một nhé.

---

## Bước 1: Tạo tài khoản Brevo và lấy API Key

Bước đầu tiên là tạo tài khoản Brevo và lấy API Key. Lý do chúng ta cần bước này là vì website của bạn không thể tự gửi email trực tiếp tới Gmail người nhận, mà cần một dịch vụ trung gian uy tín như Brevo, và API Key chính là chìa khóa xác thực tài khoản của bạn.

Các bạn truy cập trang chủ brevo chấm com và đăng ký tài khoản miễn phí bằng chính Gmail của mình.

Sau khi đăng nhập, các bạn vào mục Settings, chọn Senders, và kiểm tra xem địa chỉ Gmail của mình đã có trạng thái Verified, tức là đã xác thực hay chưa.

Tiếp theo, các bạn vào mục Settings, chọn SMTP and API, chuyển sang tab API Keys rồi bấm Generate a new API key. Các bạn đặt một cái tên bất kỳ, chọn chế độ Full access để cấp đầy đủ quyền gửi mail, rồi bấm Generate. Nhớ copy và lưu lại chuỗi khóa này ngay lập tức, vì Brevo chỉ hiển thị nó đúng một lần duy nhất.

Cuối cùng, có một bước cực kỳ quan trọng để không bị lỗi khi đưa lên Render. Các bạn vào mục Security, chọn Authorised IPs và bấm Deactivate blocking để tắt tính năng chặn IP lạ. Vì khi chạy trên Render, địa chỉ IP của máy chủ có thể thay đổi, nếu không tắt tính năng này đi thì Brevo sẽ chặn và báo lỗi 401.

---

## Bước 2: Thêm thư viện org.json vào pom.xml

Bước thứ hai là thêm thư viện JSON vào file pom.xml. Lý do cần thư viện này là vì Brevo API yêu cầu dữ liệu gửi lên phải ở định dạng JSON. Thay vì tự cộng chuỗi bằng tay rất dễ sai dấu ngoặc hoặc lỗi ký tự đặc biệt, thư viện org.json sẽ giúp chúng ta tạo đối tượng JSON cực kỳ gọn gàng và chính xác.

Các bạn mở file pom.xml, tìm đến thẻ dependencies và dán đoạn khai báo thư viện org.json vào, sau đó lưu lại để Maven tự động tải thư viện về.

---

## Bước 3: Tạo lớp EmailService

Bước thứ ba là tạo lớp EmailService trong package service để xử lý riêng nghiệp vụ gửi email. Lý do chúng ta tách riêng ra như vậy là để tuân thủ đúng mô hình MVC. Controller chỉ nên lo việc nhận yêu cầu và chuyển trang, còn phần gửi email tách riêng vào lớp Service để sau này các chức năng khác như quên mật khẩu hay xác nhận đơn hàng đều có thể gọi lại dùng chung.

Trong lớp EmailService, các bạn chú ý ba điểm quan trọng nhất sau đây.

Điểm thứ nhất, chúng ta đọc khóa API và email người gửi từ biến môi trường bằng lệnh System.getenv, tuyệt đối không viết cứng khóa API trực tiếp vào trong code. Vì nếu viết cứng rồi đẩy lên GitHub, hệ thống bảo mật sẽ phát hiện và khóa API của bạn ngay lập tức.

Điểm thứ hai, khi đóng gói dữ liệu JSON gửi sang Brevo, ta cần điền đủ bốn trường là sender, to, subject và htmlContent. Trong đó trường sender phải là địa chỉ Gmail đã xác thực trên Brevo, còn trường to bắt buộc phải là một mảng JSONArray vì một email có thể gửi cho nhiều người nhận.

Điểm thứ ba, chúng ta dùng HttpClient có sẵn của Java 17 để gửi yêu cầu HTTP POST tới đường dẫn API của Brevo kèm theo header api-key. Yêu cầu này đi qua cổng HTTPS 443 nên sẽ hoạt động mượt mà trên Render gói miễn phí. Cuối cùng, ta kiểm tra mã trạng thái trả về, nếu là 200 hoặc 201 tức là gửi thành công, còn ngược lại thì ném ra ngoại lệ kèm thông báo lỗi từ Brevo để dễ dàng kiểm tra.

---

## Bước 4: Gọi EmailService trong ContactServlet

Bước thứ tư là kết nối EmailService vào trong ContactServlet. Lý do cần bước này là để khi người dùng nhập form hợp lệ và bấm gửi, Controller sẽ gọi sang EmailService để gửi mail thật.

Các bạn khai báo đối tượng EmailService trong ContactServlet. Ở hàm doPost, ngay sau khi kiểm tra dữ liệu đầu vào hợp lệ, ta đặt lệnh gọi sendConfirmationEmail bên trong khối try catch.

Nếu gửi thành công, hệ thống sẽ chuyển hướng sang trang success.jsp. Ngược lại, nếu có bất kỳ lỗi nào như thiếu biến môi trường, sai khóa API hoặc mất mạng, khối catch sẽ bắt lỗi lại, giữ người dùng ở trang form và hiển thị thông báo lỗi màu đỏ rõ ràng chứ không bị sập trang.

---

## Bước 5: Test gửi email ở Localhost

Bước thứ năm là chạy kiểm thử ngay trên máy cá nhân trước khi đưa lên mạng, để chắc chắn toàn bộ code Java và khóa API đã hoạt động chính xác.

Các bạn mở PowerShell và dùng lệnh setx để khai báo hai biến môi trường là BREVO_API_KEY và SENDER_EMAIL. Sau khi chạy lệnh xong, các bạn bắt buộc phải tắt NetBeans rồi mở lại để phần mềm nhận diện được hai biến môi trường mới.

Bây giờ chúng ta bấm Clean and Build rồi Run dự án. Nhập họ tên và một địa chỉ email thật vào form rồi bấm Gửi. Hệ thống đã chuyển sang trang thành công, và khi mở hộp thư Gmail ra kiểm tra, các bạn có thể thấy email xác nhận đã về ngay lập tức.

---

## Bước 6: Push code lên GitHub

Bước thứ sáu là đẩy toàn bộ mã nguồn lên GitHub. Lý do cần bước này là vì Render sẽ kết nối trực tiếp với kho chứa trên GitHub để tải code về, tự động đóng gói và chạy ứng dụng. Dự án đã có sẵn các file cấu hình gitignore và Dockerfile ở thư mục gốc nên các bạn chỉ cần thao tác git cơ bản.

Các bạn tạo một repository mới trên GitHub, sau đó mở terminal tại thư mục dự án và chạy lần lượt các lệnh git init, git remote add origin với đường dẫn kho chứa của bạn, git add chấm, git commit, đổi nhánh sang main rồi git push lên.

Lưu ý nhỏ, nếu lần đầu dùng Git trên máy và gặp lỗi Author identity unknown, các bạn chỉ cần chạy hai lệnh git config để khai báo tên và email của mình, sau đó commit và push lại là xong.

---

## Bước 7: Deploy lên Render và kiểm thử thực tế

Bước cuối cùng là deploy ứng dụng lên Render để có đường dẫn website chạy trực tuyến.

Các bạn truy cập trang quản trị của Render, bấm nút New rồi chọn Web Service, sau đó kết nối tới repository GitHub vừa đẩy lên.

Ở phần cấu hình, mục Language các bạn chọn Docker, vì dự án đã có sẵn Dockerfile tự động build Maven và chạy trên máy chủ Tomcat. Ở mục Instance Type, các bạn chọn gói Free.

Kéo xuống phần Environment Variables, đây là bước rất quan trọng, các bạn bấm Add Environment Variable để thêm đúng hai biến là BREVO_API_KEY và SENDER_EMAIL giống hệt như lúc chạy ở máy cá nhân. Nhờ cách này, máy chủ Render sẽ có đủ thông tin để gửi email mà chúng ta không hề làm lộ khóa bảo mật trên GitHub.

Cuối cùng, bấm Deploy Web Service và đợi khoảng hai đến ba phút để Render tự động build và khởi chạy. Khi trạng thái chuyển sang màu xanh lá chữ Live, các bạn bấm mở đường dẫn website của mình.

Bây giờ mình sẽ thử nhập tên và email ngay trên đường dẫn Render này và bấm Gửi. Trang web báo thành công, và khi mở Gmail ra kiểm tra, email xác nhận đã gửi về đầy đủ.

---

## Phần kết

Như vậy, chỉ với vài bước đơn giản dùng Brevo HTTP API kết hợp biến môi trường và Docker, các bạn đã có thể tích hợp chức năng gửi email cho web Java MVC và deploy chạy hoàn toàn ổn định trên Render gói miễn phí. Chúc các bạn thực hiện thành công và hẹn gặp lại trong các video tiếp theo!
