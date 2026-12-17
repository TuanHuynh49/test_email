package com.mycompany.email_guide.model;

/**
 * MODEL: JavaBean đại diện cho dữ liệu form đăng ký nhận email.
 */
public class ContactRequest {

    private String fullName;
    private String email;

    public ContactRequest() {
    }

    public ContactRequest(String fullName, String email) {
        this.fullName = trimSafe(fullName);
        this.email = trimSafe(email);
    }

    private String trimSafe(String value) {
        return value == null ? "" : value.trim();
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = trimSafe(fullName);
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = trimSafe(email);
    }
}
