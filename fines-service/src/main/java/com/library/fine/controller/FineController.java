package com.library.fine.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.library.fine.dto.*;
import com.library.fine.service.FineService;

@RestController
@RequestMapping("/api/fines")
public class FineController {

    private final FineService fineService;

    public FineController(FineService fineService) {
        this.fineService = fineService;
    }

    @Operation(summary = "Create a fine")
    @ApiResponse(responseCode = "201", description = "Created")
    @ApiResponse(responseCode = "400", description = "Invalid data")
    @ApiResponse(responseCode = "403", description = "Wrong role")
    @ApiResponse(responseCode = "409", description = "Business rule broken")
    @PreAuthorize("hasAnyRole('ADMIN','LIBRARIAN','SERVICE')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FineResponse create(@Valid @RequestBody FineRequest request) {
        return fineService.create(request);
    }

    @Operation(summary = "List all fines")
    @ApiResponse(responseCode = "200", description = "Success")
    @ApiResponse(responseCode = "403", description = "Wrong role")
    @PreAuthorize("hasAnyRole('ADMIN','LIBRARIAN')")
    @GetMapping
    public List<FineResponse> getAll() {
        return fineService.getAll();
    }

    @Operation(summary = "Get a fine")
    @ApiResponse(responseCode = "200", description = "Success")
    @ApiResponse(responseCode = "403", description = "Wrong role")
    @ApiResponse(responseCode = "404", description = "Not found")
    @PreAuthorize("hasAnyRole('ADMIN','LIBRARIAN')")
    @GetMapping("/{id}")
    public FineResponse getById(@PathVariable Long id) {
        return fineService.getById(id);
    }

    @Operation(summary = "Fines of a member (a member sees only his own)")
    @ApiResponse(responseCode = "200", description = "Success")
    @ApiResponse(responseCode = "403", description = "Wrong role")
    @PreAuthorize("hasAnyRole('ADMIN','LIBRARIAN','SERVICE') or #memberId.toString() == authentication.name")
    @GetMapping("/member/{memberId}")
    public List<FineResponse> getByMember(@PathVariable Long memberId) {
        return fineService.getByMember(memberId);
    }

    @Operation(summary = "Pay a fine")
    @ApiResponse(responseCode = "200", description = "Success")
    @ApiResponse(responseCode = "403", description = "Wrong role")
    @ApiResponse(responseCode = "404", description = "Not found")
    @ApiResponse(responseCode = "409", description = "Business rule broken")
    @PreAuthorize("hasAnyRole('ADMIN','LIBRARIAN')")
    @PatchMapping("/{id}/pay")
    public FineResponse pay(@PathVariable Long id) {
        return fineService.pay(id);
    }
}
