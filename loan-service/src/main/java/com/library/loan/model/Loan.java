package com.library.loan.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import org.hibernate.annotations.Check;

@Entity
@Table(name = "loans")
@Check(constraints = "due_date > borrow_date")    // OCL: validDates
public class Loan {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long memberId;
    private Long bookId;
    private LocalDate borrowDate;
    private LocalDate dueDate;
    private LocalDate returnDate;

    protected Loan() { }

    public Loan(Long memberId, Long bookId) {
        this.memberId = memberId;
        this.bookId = bookId;
        this.borrowDate = LocalDate.now();
        this.dueDate = borrowDate.plusDays(14);
    }

    public void markReturned() { returnDate = LocalDate.now(); }

    public LoanStatus getStatus() {
        if (returnDate != null) return LoanStatus.RETURNED;
        return LocalDate.now().isAfter(dueDate) ? LoanStatus.OVERDUE : LoanStatus.BORROWED;
    }

    public Long getId() { return id; }
    public Long getMemberId() { return memberId; }
    public Long getBookId() { return bookId; }
    public LocalDate getBorrowDate() { return borrowDate; }
    public LocalDate getDueDate() { return dueDate; }
    public LocalDate getReturnDate() { return returnDate; }
}
