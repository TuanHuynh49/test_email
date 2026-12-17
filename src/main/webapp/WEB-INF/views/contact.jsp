<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Gửi Liên Hệ &amp; Xác Nhận Email | Java MVC</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/style.css">
</head>
<body>
    <main class="page-wrapper">
        <div class="card-grid">
            <!-- Cột trái: Giới thiệu kiến trúc MVC -->
            <section class="info-panel">
                <div>
                    <div class="badge-tag">Java Web &bull; Servlet &amp; JSP &bull; MVC</div>
                    <h1>Form Liên Hệ &amp; Gửi Email Tự Động</h1>
                    <p class="subtitle">
                        Ứng dụng mẫu minh họa mô hình MVC kết hợp gửi email xác nhận qua HTTP API,
                        hoạt động ổn định cả ở Localhost lẫn khi deploy lên Render.
                    </p>

                    <div class="mvc-steps">
                        <div class="mvc-step">
                            <div class="mvc-letter">M</div>
                            <div>
                                <strong>Model (ContactRequest.java)</strong>
                                <span>JavaBean đóng gói dữ liệu biểu mẫu.</span>
                            </div>
                        </div>
                        <div class="mvc-step">
                            <div class="mvc-letter">V</div>
                            <div>
                                <strong>View (contact.jsp / success.jsp)</strong>
                                <span>Hiển thị giao diện người dùng và kết quả phản hồi.</span>
                            </div>
                        </div>
                        <div class="mvc-step">
                            <div class="mvc-letter">C</div>
                            <div>
                                <strong>Controller (ContactServlet.java)</strong>
                                <span>Nhận request, kiểm tra dữ liệu (validate), gọi EmailService và điều hướng View.</span>
                            </div>
                        </div>
                    </div>
                </div>

                <div class="info-footer">
                    Email xác nhận sẽ được gửi trực tiếp về hộp thư bạn nhập trong biểu mẫu.
                </div>
            </section>

            <!-- Cột phải: Form nhập liệu -->
            <section class="form-panel">
                <div class="form-header">
                    <h2>Nhập thông tin của bạn</h2>
                    <p>Điền đầy đủ các trường bên dưới rồi bấm gửi để nhận email xác nhận.</p>
                </div>

                <c:if test="${not empty errorMessage}">
                    <div class="alert alert-error" role="alert">
                        <span>&#9888;</span>
                        <span><c:out value="${errorMessage}" /></span>
                    </div>
                </c:if>

                <form id="contactForm" action="${pageContext.request.contextPath}/contact" method="post" novalidate>
                    <div class="form-group">
                        <label for="fullName">Họ và tên <span class="required">*</span></label>
                        <input
                            type="text"
                            id="fullName"
                            name="fullName"
                            class="form-control"
                            placeholder="Nguyễn Văn A"
                            value="<c:out value='${contact.fullName}' />"
                            required
                        >
                    </div>

                    <div class="form-group">
                        <label for="email">Email nhận xác nhận <span class="required">*</span></label>
                        <input
                            type="email"
                            id="email"
                            name="email"
                            class="form-control"
                            placeholder="sinhvien@gmail.com"
                            value="<c:out value='${contact.email}' />"
                            required
                        >
                    </div>

                    <button type="submit" id="submitBtn" class="btn btn-primary">
                        Gửi thông tin &amp; Nhận Email
                    </button>
                </form>
            </section>
        </div>
    </main>

    <script>
        const form = document.getElementById('contactForm');
        const submitBtn = document.getElementById('submitBtn');
        form.addEventListener('submit', function () {
            submitBtn.disabled = true;
            submitBtn.textContent = 'Đang xử lý và gửi email...';
        });
    </script>
</body>
</html>
