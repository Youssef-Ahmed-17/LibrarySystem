package com.library.fine.repository;

import com.library.fine.model.Fine;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FineRepository extends JpaRepository<Fine, Long> {
    List<Fine> findByMemberId(Long memberId);
    boolean existsByLoanId(Long loanId);
}
