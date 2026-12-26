package com.bulteslim.exception;

public class InvalidCurrentPasswordException
        extends RuntimeException {

    public InvalidCurrentPasswordException() {
        super("Mevcut parola hatalı.");
    }
}