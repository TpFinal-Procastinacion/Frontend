package com.launcher.antiadiccion.domain.account;

/** Resultado tipado sin detalles del proveedor; error nulo significa éxito. */
public record OperationResult(AccountError error) {
    public static final OperationResult SUCCESS = new OperationResult(null);

    public static OperationResult failure(AccountError error) {
        return new OperationResult(error);
    }

    public boolean isSuccess() {
        return error == null;
    }
}
