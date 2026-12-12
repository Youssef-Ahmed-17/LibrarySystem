package com.library.loan.repository;

import com.library.loan.model.Loan;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LoanRepository extends JpaRepository<Loan, Long> {
    List<Loan> findByMemberId(Long memberId);
    List<Loan> findByBookId(Long bookId);
    long countByMemberIdAndReturnDateIsNull(Long memberId);
}
