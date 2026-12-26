package com.bulteslim.exception;

public class StaleUserVersionException extends RuntimeException {

    public StaleUserVersionException() {
        super(
                "Kullanıcı bilgileri başka bir işlem tarafından "
                        + "güncellendi. Lütfen bilgileri yenileyiniz."
        );
    }
}