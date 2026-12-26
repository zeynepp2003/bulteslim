package com.bulteslim.exception;

public class ClaimNotFoundException
        extends RuntimeException {

    public ClaimNotFoundException() {

        super("Teslim talebi bulunamadı.");
    }
}