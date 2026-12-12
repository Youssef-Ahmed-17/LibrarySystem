package com.library.loan.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.library.loan.dto.*;
import com.library.loan.service.LoanService;

@RestController
@RequestMapping("/api/loans")
public class LoanController {

    private final LoanService loanService;

    public LoanController(LoanService loanService) {
        this.loanService = loanService;
    }

    @Operation(summary = "Borrow a book (a member borrows only for himself)")
    @ApiResponse(responseCode = "201", description = "Created")
    @ApiResponse(responseCode = "400", description = "Invalid data")
    @ApiResponse(responseCode = "403", description = "Wrong role")
    @ApiResponse(responseCode = "404", description = "Not found")
    @ApiResponse(responseCode = "409", description = "Business rule broken")
    @PreAuthorize("hasAnyRole('ADMIN','LIBRARIAN') or #request.memberId().toString() == authentication.name")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LoanResponse borrow(@Valid @RequestBody LoanRequest request) {
        return loanService.borrow(request);
    }

    @Operation(summary = "Return a book")
    @ApiResponse(responseCode = "200", description = "Success")
    @ApiResponse(responseCode = "403", description = "Wrong role")
    @ApiResponse(responseCode = "404", description = "Not found")
    @ApiResponse(responseCode = "409", description = "Business rule broken")
    @PreAuthorize("hasAnyRole('ADMIN','LIBRARIAN')")
    @PatchMapping("/{id}/return")
    public LoanResponse returnBook(@PathVariable Long id) {
        return loanService.returnBook(id);
    }

    @Operation(summary = "List all loans")
    @ApiResponse(responseCode = "200", description = "Success")
    @ApiResponse(responseCode = "403", description = "Wrong role")
    @PreAuthorize("hasAnyRole('ADMIN','LIBRARIAN')")
    @GetMapping
    public List<LoanResponse> getAll() {
        return loanService.getAll();
    }

    @Operation(summary = "Get a loan")
    @ApiResponse(responseCode = "200", description = "Success")
    @ApiResponse(responseCode = "403", description = "Wrong role")
    @ApiResponse(responseCode = "404", description = "Not found")
    @PreAuthorize("hasAnyRole('ADMIN','LIBRARIAN')")
    @GetMapping("/{id}")
    public LoanResponse getById(@PathVariable Long id) {
        return loanService.getById(id);
    }

    @Operation(summary = "Loans of a member (a member sees only his own)")
    @ApiResponse(responseCode = "200", description = "Success")
    @ApiResponse(responseCode = "403", description = "Wrong role")
    @PreAuthorize("hasAnyRole('ADMIN','LIBRARIAN') or #memberId.toString() == authentication.name")
    @GetMapping("/member/{memberId}")
    public List<LoanResponse> getByMember(@PathVariable Long memberId) {
        return loanService.getByMember(memberId);
    }

    @Operation(summary = "Loans of a book")
    @ApiResponse(responseCode = "200", description = "Success")
    @ApiResponse(responseCode = "403", description = "Wrong role")
    @PreAuthorize("hasAnyRole('ADMIN','LIBRARIAN')")
    @GetMapping("/book/{bookId}")
    public List<LoanResponse> getByBook(@PathVariable Long bookId) {
        return loanService.getByBook(bookId);
    }
}
