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