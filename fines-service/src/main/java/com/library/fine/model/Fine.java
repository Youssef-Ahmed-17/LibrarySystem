package com.library.fine.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.hibernate.annotations.Check;

@Entity
@Table(name = "fines")
@Check(constraints = "amount > 0")          // OCL: positiveAmount
public class Fine {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true)  // OCL: oneFinePerLoan
    private Long loanId;
    private Long memberId;
    private BigDecimal amount;
    private LocalDate issuedDate;
    private boolean paid;

    protected Fine() { }

    public Fine(Long loanId, Long memberId, BigDecimal amount) {
        this.loanId = loanId;
        this.memberId = memberId;
        this.amount = amount;
        this.issuedDate = LocalDate.now();
    }

    public void pay() { paid = true; }

    public Long getId() { return id; }
    public Long getLoanId() { return loanId; }
    public Long getMemberId() { return memberId; }
    public BigDecimal getAmount() { return amount; }
    public LocalDate getIssuedDate() { return issuedDate; }
    public boolean isPaid() { return paid; }
}
