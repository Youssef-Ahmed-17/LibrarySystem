package com.library.member.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

public record LoginRequest(
        @Schema(example = "admin@library.com") @NotBlank @Email String email,
        @Schema(example = "admin12345") @NotBlank String password) {
}
