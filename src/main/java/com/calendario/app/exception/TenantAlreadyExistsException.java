package com.calendario.app.exception;

public class TenantAlreadyExistsException extends RuntimeException {
    public TenantAlreadyExistsException(Throwable cause) {
        super("Tenant already exists", cause);
    }
}
