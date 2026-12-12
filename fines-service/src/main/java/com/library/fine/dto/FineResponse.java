package com.library.fine.dto;

import com.library.fine.model.Fine;
import java.math.BigDecimal;
import java.time.LocalDate;

public record FineResponse(Long id, Long loanId, Long memberId, BigDecimal amount,
                           LocalDate issuedDate, boolean paid) {

    public static FineResponse from(Fine f) {
        return new FineResponse(f.getId(), f.getLoanId(), f.getMemberId(), f.getAmount(),
                f.getIssuedDate(), f.isPaid());
    }
}
