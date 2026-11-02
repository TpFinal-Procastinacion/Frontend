package com.launcher.antiadiccion.domain.account;

public record AuthResult(String uid, AccountError error) {
    public static AuthResult success(String uid) {
        return new AuthResult(uid, null);
    }

    public static AuthResult failure(AccountError error) {
        return new AuthResult(null, error);
    }

    public boolean isSuccess() {
        return error == null;
    }
}
