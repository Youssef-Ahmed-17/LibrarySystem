package com.library.loan.dto;

import com.library.loan.model.Loan;
import com.library.loan.model.LoanStatus;
import java.time.LocalDate;

public record LoanResponse(Long id, Long memberId, Long bookId, LocalDate borrowDate,
                           LocalDate dueDate, LocalDate returnDate, LoanStatus status) {

    public static LoanResponse from(Loan l) {
        return new LoanResponse(l.getId(), l.getMemberId(), l.getBookId(), l.getBorrowDate(),
                l.getDueDate(), l.getReturnDate(), l.getStatus());
    }
}
