package com.library.loan.client;

import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient(name = "fine-service")
public interface FineClient {

    record FineInfo(boolean paid) { }
    record NewFine(Long loanId, Long memberId, int overdueDays) { }

    @GetMapping("/api/fines/member/{memberId}")
    List<FineInfo> getFines(@PathVariable("memberId") Long memberId);

    @PostMapping("/api/fines")
    void createFine(@RequestBody NewFine fine);
}
