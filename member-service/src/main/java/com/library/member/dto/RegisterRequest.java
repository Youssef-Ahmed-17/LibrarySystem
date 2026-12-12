package com.library.member.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

public record RegisterRequest(
        @Schema(example = "Sara") @NotBlank String firstName,
        @Schema(example = "Ali") @NotBlank String lastName,
        @Schema(example = "sara@mail.com") @NotBlank @Email String email,
        @Schema(example = "01012345678") @NotNull @Pattern(regexp = "[0-9]{11}", message = "must be 11 digits") String phone,
        String address,
        @Schema(example = "password123") @NotNull @Size(min = 8) String password) {
}
