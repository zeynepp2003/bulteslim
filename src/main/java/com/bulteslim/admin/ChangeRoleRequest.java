package com.bulteslim.admin;

import com.bulteslim.user.Role;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;

public record ChangeRoleRequest(

        @NotNull(message = "Kullanıcı rolü zorunludur.")
        Role role

) {

    @AssertTrue(
            message = "Yalnızca STUDENT veya STAFF rolü atanabilir."
    )
    public boolean isRoleAllowed() {

        if (role == null) {
            return true;
        }

        return role == Role.STUDENT
                || role == Role.STAFF;
    }
}