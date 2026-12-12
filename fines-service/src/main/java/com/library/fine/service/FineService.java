package com.library.fine.service;

import com.library.fine.dto.*;
import com.library.fine.model.Fine;
import com.library.fine.repository.FineRepository;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class FineService {

    private static final BigDecimal FINE_PER_DAY = BigDecimal.TEN;
    private final FineRepository repository;

    public FineService(FineRepository repository) {
        this.repository = repository;
    }

    public FineResponse create(FineRequest r) {
        if (repository.existsByLoanId(r.loanId())) {     // OCL: oneFinePerLoan
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This loan already has a fine");
        }
        BigDecimal amount = FINE_PER_DAY.multiply(BigDecimal.valueOf(r.overdueDays()));
        return FineResponse.from(repository.save(new Fine(r.loanId(), r.memberId(), amount)));
    }

    public List<FineResponse> getAll() {
        return repository.findAll().stream().map(FineResponse::from).toList();
    }

    public FineResponse getById(Long id) {
        return FineResponse.from(find(id));
    }

    public List<FineResponse> getByMember(Long memberId) {
        return repository.findByMemberId(memberId).stream().map(FineResponse::from).toList();
    }

    public FineResponse pay(Long id) {
        Fine fine = find(id);
        if (fine.isPaid()) {                              // OCL: notPaid
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Fine is already paid");
        }
        fine.pay();
        return FineResponse.from(fine);
    }

    private Fine find(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Fine not found"));
    }
}
