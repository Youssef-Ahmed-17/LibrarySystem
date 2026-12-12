package com.library.book.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

public record BookRequest(
        @Schema(example = "Clean Code") @NotBlank String title,
        @Schema(example = "Robert Martin") @NotBlank String author,
        @Schema(example = "9780132350884") @NotBlank String isbn,
        @Schema(example = "Software") @NotBlank String category,
        @Schema(example = "3") @NotNull @Min(1) Integer totalCopies,
        @Schema(example = "2008") @NotNull @Min(1000) Integer publishedYear) {
}
