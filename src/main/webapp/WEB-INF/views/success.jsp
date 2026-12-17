<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Gửi Thành Công | Java MVC</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/style.css">
</head>
<body>
    <main class="page-wrapper">
        <div class="success-card">
            <div class="status-icon sent">&#10003;</div>
            <h1>Gửi thông tin thành công!</h1>
            <p class="desc">
                Hệ thống đã tiếp nhận biểu mẫu và gửi email xác nhận về địa chỉ
                <strong><c:out value="${contact.email}" /></strong>.
            </p>
            <div class="alert alert-success">
                <span>&#9993;</span>
                <span>Check mail đi nhé! (Nếu chưa thấy ở Hộp thư đến, hãy kiểm tra thêm mục Spam/Quảng cáo).</span>
            </div>

            <div class="summary-box">
                <div class="summary-row">
                    <span class="summary-label">Họ và tên</span>
                    <span class="summary-value"><c:out value="${contact.fullName}" /></span>
                </div>
                <div class="summary-row">
                    <span class="summary-label">Email</span>
                    <span class="summary-value"><c:out value="${contact.email}" /></span>
                </div>
            </div>

            <a href="${pageContext.request.contextPath}/contact" class="btn btn-secondary">
                &larr; Gửi một biểu mẫu khác
            </a>
        </div>
    </main>
</body>
</html>
