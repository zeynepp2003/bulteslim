package com.bulteslim.exception;

public class InvalidCredentialsException extends RuntimeException {

    public InvalidCredentialsException() {
        super("E-posta adresi veya parola hatalı.");
    }
}