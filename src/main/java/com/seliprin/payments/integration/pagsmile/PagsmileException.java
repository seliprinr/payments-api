package com.seliprin.payments.integration.pagsmile;

public class PagsmileException extends RuntimeException {

    private final boolean unavailable;

    public PagsmileException(String message, boolean unavailable, Throwable cause) {
        super(message, cause);
        this.unavailable = unavailable;
    }

    public boolean isUnavailable() {
        return unavailable;
    }
}