package com.library.fine.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

public record FineRequest(
        @Schema(example = "1") @NotNull @Positive Long loanId,
        @Schema(example = "3") @NotNull @Positive Long memberId,
        @Schema(example = "5") @NotNull @Positive Integer overdueDays) {
}
