package com.example.onestepcredit.domain.model;

public enum UserRole {
    COMMERCIAL,

    ADMIN;

    public String authority() {
        return "ROLE_" + name();
    }
}
