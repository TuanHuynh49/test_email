package com.mycompany.email_guide.controller;

import com.mycompany.email_guide.service.EmailService;
import com.mycompany.email_guide.model.ContactRequest;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.regex.Pattern;


/**
 * CONTROLLER: Tiếp nhận HTTP Request từ người dùng, kiểm tra dữ liệu (validate),
 * đóng gói Model và điều hướng (forward) sang View (JSP) tương ứng.
 */
@WebServlet(name = "ContactServlet", urlPatterns = {"/contact"})
public class ContactServlet extends HttpServlet {
    private final EmailService emailService = new EmailService();
    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
    );

    /**
     * GET /contact -> Hiển thị trang form nhập thông tin.
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.getRequestDispatcher("/WEB-INF/views/contact.jsp").forward(request, response);
    }

    /**
     * POST /contact -> Nhận dữ liệu từ form, kiểm tra hợp lệ và trả kết quả.
     */
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // Đảm bảo đọc tiếng Việt có dấu không bị lỗi font
        request.setCharacterEncoding("UTF-8");
        response.setCharacterEncoding("UTF-8");

        // 1. Lấy dữ liệu từ form và đóng gói vào Model
        String fullName = request.getParameter("fullName");
        String email = request.getParameter("email");

        ContactRequest contact = new ContactRequest(fullName, email);

        // 2. Kiểm tra dữ liệu đầu vào (validate) tại Controller
        String validationError = validate(contact);
        if (validationError != null) {
            request.setAttribute("errorMessage", validationError);
            request.setAttribute("contact", contact);
            request.getRequestDispatcher("/WEB-INF/views/contact.jsp").forward(request, response);
            return;
        }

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
    }

    /**
     * Kiểm tra dữ liệu đầu vào hợp lệ.
     *
     * @return Chuỗi thông báo lỗi nếu không hợp lệ, hoặc null nếu hợp lệ.
     */
    private String validate(ContactRequest contact) {
        if (contact.getFullName() == null || contact.getFullName().isEmpty()) {
            return "Vui lòng nhập họ và tên.";
        }
        if (contact.getEmail() == null || contact.getEmail().isEmpty()) {
            return "Vui lòng nhập địa chỉ email.";
        }
        if (!EMAIL_PATTERN.matcher(contact.getEmail()).matches()) {
            return "Địa chỉ email không đúng định dạng.";
        }
        return null;
    }
}
