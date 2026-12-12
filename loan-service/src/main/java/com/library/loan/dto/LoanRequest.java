package com.library.loan.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

public record LoanRequest(
        @Schema(example = "3") @NotNull @Positive Long memberId,
        @Schema(example = "1") @NotNull @Positive Long bookId) {
}
