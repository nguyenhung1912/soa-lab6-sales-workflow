package com.soa.workflow.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Login credentials payload forwarded to Auth Service (Lab 2).
 */
public class LoginRequest {

    @Schema(description = "Tên đăng nhập", example = "your_username")
    private String userName;

    @Schema(description = "Mật khẩu", example = "your_password")
    private String password;

    public LoginRequest() {
    }

    public LoginRequest(String userName, String password) {
        this.userName = userName;
        this.password = password;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
