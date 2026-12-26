package com.bulteslim.exception;

public class StaleItemVersionException extends RuntimeException {

    public StaleItemVersionException() {
        super(
                "İlan başka bir işlem tarafından güncellendi. "
                        + "Lütfen ilan bilgilerini yenileyiniz."
        );
    }
}