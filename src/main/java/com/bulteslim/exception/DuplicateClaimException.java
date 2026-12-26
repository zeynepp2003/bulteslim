package com.bulteslim.exception;

public class DuplicateClaimException
        extends RuntimeException {

    public DuplicateClaimException() {

        super(
                "Bu ilan için zaten aktif bir "
                        + "teslim talebiniz bulunmaktadır."
        );
    }
}