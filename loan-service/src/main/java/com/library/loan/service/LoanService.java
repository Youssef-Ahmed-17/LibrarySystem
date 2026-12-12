package com.library.loan.service;

import com.library.loan.client.*;
import com.library.loan.dto.*;
import com.library.loan.model.*;
import com.library.loan.repository.LoanRepository;
import feign.FeignException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class LoanService {

    private static final int MAX_ACTIVE_LOANS = 3;

    private final LoanRepository repository;
    private final MemberClient memberClient;
    private final BookClient bookClient;
    private final FineClient fineClient;

    public LoanService(LoanRepository repository, MemberClient memberClient,
                       BookClient bookClient, FineClient fineClient) {
        this.repository = repository;
        this.memberClient = memberClient;
        this.bookClient = bookClient;
        this.fineClient = fineClient;
    }

    public LoanResponse borrow(LoanRequest request) {
        if (!memberClient.getMember(request.memberId()).active()) {
            throw conflict("Member is not active");
        }
        if (repository.countByMemberIdAndReturnDateIsNull(request.memberId()) >= MAX_ACTIVE_LOANS) {
            throw conflict("Member already has 3 books");
        }
        if (fineClient.getFines(request.memberId()).stream().anyMatch(f -> !f.paid())) {
            throw conflict("Member has unpaid fines");
        }
        Loan loan = repository.save(new Loan(request.memberId(), request.bookId()));
        bookClient.borrowCopy(request.bookId());
        return LoanResponse.from(loan);
    }

    public LoanResponse returnBook(Long id) {
        Loan loan = find(id);
        if (loan.getReturnDate() != null) {
            throw conflict("Book has already been returned");
        }
        loan.markReturned();
        int lateDays = (int) ChronoUnit.DAYS.between(loan.getDueDate(), LocalDate.now());
        if (lateDays > 0) {                                                  // OCL: lateFine
            try {
                fineClient.createFine(new FineClient.NewFine(loan.getId(), loan.getMemberId(), lateDays));
            } catch (FeignException.Conflict alreadyCreated) {
                // the fine was created in an earlier attempt
            }
        }
        bookClient.returnCopy(loan.getBookId());
        return LoanResponse.from(loan);
    }

    public List<LoanResponse> getAll() {
        return repository.findAll().stream().map(LoanResponse::from).toList();
    }

    public LoanResponse getById(Long id) {
        return LoanResponse.from(find(id));
    }

    public List<LoanResponse> getByMember(Long memberId) {
        return repository.findByMemberId(memberId).stream().map(LoanResponse::from).toList();
    }

    public List<LoanResponse> getByBook(Long bookId) {
        return repository.findByBookId(bookId).stream().map(LoanResponse::from).toList();
    }

    private Loan find(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Loan not found"));
    }

    private ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
