# Hướng Dẫn Tích Hợp Gửi Email & Deploy Java Web MVC Lên Render

Tài liệu dành cho sinh viên đã có sẵn form MVC cơ bản (Servlet + JSP) nhưng **chưa làm chức năng gửi email** và muốn deploy lên **Render Free** chạy thành công.

---

## 0. Lý do hay bị lỗi khi lên Render & Cách khắc phục

- **Vấn đề:** Đa số sinh viên dùng `Jakarta Mail` kết nối Gmail SMTP (`smtp.gmail.com`, cổng `587` hoặc `465`). Chạy ở **Localhost** thì gửi được, nhưng deploy lên **Render Free** sẽ bị treo và báo lỗi **Connection Timeout**.
- **Nguyên nhân:** Render Free **chặn toàn bộ cổng SMTP outbound (`25`, `465`, `587`)** để chống spam.
- **Cách khắc phục:**
  1. Gửi email qua **HTTP API (cổng HTTPS `443`)** bằng **Brevo** (miễn phí 300 email/ngày, dùng chính Gmail cá nhân làm người gửi, **không cần bật 2FA / App Password**, không cần mua tên miền riêng).
  2. Dùng `java.net.http.HttpClient` có sẵn trong **Java 17** (không cần cài `Jakarta Mail`).
  3. Lưu API Key trong **Biến môi trường (Environment Variables)** — tuyệt đối không viết cứng vào code rồi push lên GitHub (sẽ bị khóa key).

---

## Bước 1: Tạo tài khoản Brevo và lấy API Key

> **Tại sao cần bước này?** Web của bạn không thể tự bắn email thẳng vào Gmail người nhận (sẽ bị chặn hoặc rơi spam). Ta cần **Brevo** làm dịch vụ trung gian gửi mail qua cổng HTTPS `443`, và **API Key** đóng vai trò "chìa khóa xác thực" chứng minh request là của bạn.

1. Đăng ký miễn phí tại [https://www.brevo.com](https://www.brevo.com) bằng Gmail của bạn.
2. **Kiểm tra email gửi (Sender):** Vào **Settings → Senders, Domains & Dedicated IPs → Senders**, đảm bảo Gmail của bạn có trạng thái **Verified**.
3. **Tạo API Key:**
   - Vào **Settings → SMTP & API → tab API Keys** → bấm **Generate a new API key**.
   - Đặt tên bất kỳ → chọn **Full access** (hoặc tick quyền *Transactional emails*) → bấm **Generate**.
   - **Copy lưu lại ngay** chuỗi key (dạng `xkeysib-...`) vì Brevo chỉ hiện 1 lần.
4. **Tắt chặn IP lạ (quan trọng để chạy được trên Render):**
   - Vào [https://app.brevo.com/security/authorised_ips](https://app.brevo.com/security/authorised_ips) → bấm **Deactivate blocking** (tránh lỗi `401 unrecognised IP address` khi IP mạng nhà hoặc server Render thay đổi).

---

## Bước 2: Thêm thư viện `org.json` vào `pom.xml`

> **Tại sao cần bước này?** Brevo API nhận dữ liệu dạng **JSON**. Nếu tự cộng chuỗi `"{ \"email\": \"" + ...` bằng tay rất dễ sai dấu ngoặc kép hoặc lỗi khi có ký tự đặc biệt. Thư viện `org.json` giúp đóng gói `JSONObject` / `JSONArray` gọn và chuẩn 100%.

Mở `pom.xml`, thêm dependency sau vào trong `<dependencies>`:

```xml
<dependency>
    <groupId>org.json</groupId>
    <artifactId>json</artifactId>
    <version>20240303</version>
</dependency>
```

---

## Bước 3: Tạo lớp `EmailService.java` (tách riêng nghiệp vụ gửi email)

> **Tại sao cần bước này?** Theo chuẩn MVC, `ContactServlet` chỉ nên lo nhận request & điều hướng View. Tách riêng logic gửi email sang `EmailService` giúp code gọn gàng và **dễ tái sử dụng** cho nhiều tính năng khác sau này (Quên mật khẩu, Xác nhận đơn hàng, OTP...).

Tạo package `service` và file `src/main/java/com/mycompany/email_guide/service/EmailService.java`:

```java
package com.mycompany.email_guide.service;

import com.mycompany.email_guide.model.ContactRequest;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.json.JSONArray;
import org.json.JSONObject;

public class EmailService {

    private static final String BREVO_API_URL = "https://api.brevo.com/v3/smtp/email";

    public void sendConfirmationEmail(ContactRequest contact) throws Exception {
        // 1. Đọc API Key và email gửi từ biến môi trường
        String apiKey = System.getenv("BREVO_API_KEY");
        String senderEmail = System.getenv("SENDER_EMAIL");

        if (apiKey == null || apiKey.isBlank() || senderEmail == null || senderEmail.isBlank()) {
            throw new IllegalStateException("Thiếu biến môi trường BREVO_API_KEY hoặc SENDER_EMAIL!");
        }

        // 2. Tạo nội dung HTML cho email
        String htmlContent = """
                <h2>Xác nhận đăng ký thành công</h2>
                <p>Xin chào <strong>%s</strong>,</p>
                <p>Cảm ơn bạn đã điền biểu mẫu! Email xác nhận từ Java Web MVC đã gửi thành công.</p>
                """.formatted(contact.getFullName());

        // 3. Tạo JSON payload chuẩn Brevo API
        JSONObject payload = new JSONObject();
        payload.put("sender", new JSONObject()
                .put("name", "Java MVC Demo")
                .put("email", senderEmail));
        payload.put("to", new JSONArray()
                .put(new JSONObject()
                        .put("email", contact.getEmail())
                        .put("name", contact.getFullName())));
        payload.put("subject", "[Xác nhận] Đăng ký thành công");
        payload.put("htmlContent", htmlContent);

        // 4. Gửi HTTPS POST qua cổng 443 bằng HttpClient (Java 17)
        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BREVO_API_URL))
                .header("accept", "application/json")
                .header("content-type", "application/json")
                .header("api-key", apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(payload.toString()))
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        // 5. Brevo trả 201 Created khi gửi thành công
        if (response.statusCode() != 200 && response.statusCode() != 201) {
            throw new RuntimeException("Gửi email thất bại (" + response.statusCode() + "): " + response.body());
        }
    }
}
```

### 3 điểm quan trọng nhất cần nhấn mạnh trong `EmailService.java`:
1. **`System.getenv("BREVO_API_KEY")` & `System.getenv("SENDER_EMAIL")`:** Không bao giờ viết cứng API Key trong code (push lên GitHub sẽ bị khóa key ngay); cùng 1 dòng code này tự đọc biến môi trường ở cả Windows Localhost lẫn Render.
2. **Cấu trúc JSON 4 trường của Brevo:** `sender` (email đã Verified), `to` (**phải là `JSONArray`** vì có thể gửi nhiều người), `subject` và `htmlContent`.
3. **Header `api-key` + `POST` tới `https://api.brevo.com/v3/smtp/email`:** Gửi qua **cổng HTTPS 443** để vượt qua giới hạn chặn cổng SMTP (`25/465/587`) của Render Free.

---

## Bước 4: Gọi `EmailService` trong Controller (`ContactServlet.java`)

> **Tại sao cần bước này?** Kết nối luồng MVC: khi người dùng submit form hợp lệ, `ContactServlet` sẽ gọi `EmailService` gửi mail thật; nếu có lỗi (sai key, mất mạng...) thì `try-catch` bắt lỗi và hiển thị thông báo rõ ràng trên `contact.jsp` thay vì bị sập trang lỗi 500.

Mở `ContactServlet.java`, khai báo `EmailService` và gọi trong `doPost(...)` ngay sau bước validate:

```java
import com.mycompany.email_guide.service.EmailService;

// Khai báo trong class ContactServlet:
private final EmailService emailService = new EmailService();

// Trong doPost(...) ngay sau bước validate:
try {
    emailService.sendConfirmationEmail(contact);
    request.setAttribute("contact", contact);
    request.getRequestDispatcher("/WEB-INF/views/success.jsp").forward(request, response);
} catch (Exception ex) {
    ex.printStackTrace();
    request.setAttribute("errorMessage", "Không thể gửi email lúc này: " + ex.getMessage());
    request.setAttribute("contact", contact);
    request.getRequestDispatcher("/WEB-INF/views/contact.jsp").forward(request, response);
}
```

---

## Bước 5: Test gửi email ở Localhost (Windows + NetBeans)

> **Tại sao cần bước này?** Luôn kiểm tra gửi mail thành công ở máy cá nhân trước khi deploy để chắc chắn code Java và API Key hoạt động đúng; dùng `setx` cài biến môi trường trên Windows để giữ nguyên quy tắc không viết key vào code.

1. Mở **PowerShell** và cài 2 biến môi trường:
   ```powershell
   setx BREVO_API_KEY "xkeysib-..."
   setx SENDER_EMAIL "email-da-verify-tren-brevo@gmail.com"
   ```
2. **Tắt NetBeans rồi mở lại** *(bắt buộc để NetBeans/Tomcat nạp biến môi trường mới)*.
3. Chuột phải project → **Clean and Build** → **Run**.
4. Nhập tên + email vào form → bấm Gửi → kiểm tra hộp thư đến thấy mail về là thành công ở Localhost!

---

## Bước 6: Push code lên GitHub

> **Tại sao cần bước này?** Render lấy mã nguồn trực tiếp từ GitHub để build và tự động deploy lại mỗi khi bạn có chỉnh sửa code mới.

1. Tạo repository mới trên [https://github.com/new](https://github.com/new) (không tick Add README).
2. Mở terminal tại thư mục project và chạy:
   ```powershell
   git init
   git remote add origin https://github.com/<USERNAME>/<TEN_REPO>.git
   git add .
   git commit -m "Java Web MVC form with Brevo email"
   git branch -M main
   git push -u origin main
   ```
   *(Nếu lần đầu dùng Git bị báo lỗi `Author identity unknown`, chạy thêm 2 lệnh sau rồi `git commit` lại:)*
   ```powershell
   git config --global user.name "Ten Cua Ban"
   git config --global user.email "email-cua-ban@gmail.com"
   ```

---

## Bước 7: Deploy lên Render & Test thành công

> **Tại sao cần bước này?** Đưa ứng dụng lên Internet với link HTTPS thật; bước thêm **Environment Variables** trên Render giúp server có `BREVO_API_KEY` và `SENDER_EMAIL` mà không cần lưu bí mật trong GitHub.

1. Vào [https://dashboard.render.com](https://dashboard.render.com) → bấm **New +** → chọn **Web Service**.
2. Kết nối tới repository GitHub vừa push.
3. Cấu hình:
   - **Language:** chọn **Docker** *(Render tự nhận `Dockerfile`)*
   - **Instance Type:** chọn **Free**
4. Kéo xuống mục **Environment Variables** → bấm **Add Environment Variable** thêm đúng 2 biến:
   - `BREVO_API_KEY` = `xkeysib-...`
   - `SENDER_EMAIL` = `email-da-verify-tren-brevo@gmail.com`
5. Bấm **Deploy Web Service** và đợi build xong (~2–3 phút) đến khi hiện trạng thái **Live**.
6. Mở link `https://<ten-app>.onrender.com` → nhập tên & email thật → bấm gửi → mở Gmail kiểm tra email xác nhận đã về!
