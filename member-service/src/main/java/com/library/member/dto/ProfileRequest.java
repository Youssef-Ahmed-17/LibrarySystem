package com.library.member.dto;

import jakarta.validation.constraints.*;

public record ProfileRequest(
        @NotBlank String firstName,
        @NotBlank String lastName,
        @NotNull @Pattern(regexp = "[0-9]{11}", message = "must be 11 digits") String phone,
        String address) {
}
