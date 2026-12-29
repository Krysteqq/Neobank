package io.github.krysteq.neobank.auth;

import jakarta.validation.constraints.NotBlank;

public record RefreshRequest (

        @NotBlank
        String refreshToken
) {

}
