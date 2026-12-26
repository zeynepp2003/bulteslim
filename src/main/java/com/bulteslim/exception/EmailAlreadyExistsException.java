package com.bulteslim.exception;

public class EmailAlreadyExistsException extends RuntimeException {

    public EmailAlreadyExistsException() {
        super("Bu e-posta adresi zaten kayıtlı.");
    }

    public EmailAlreadyExistsException(Throwable cause) {
        super("Bu e-posta adresi zaten kayıtlı.", cause);
    }
}