package com.library.loan.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

@FeignClient(name = "book-service")
public interface BookClient {

    @PostMapping("/api/books/{id}/borrow")
    void borrowCopy(@PathVariable("id") Long id);

    @PostMapping("/api/books/{id}/return")
    void returnCopy(@PathVariable("id") Long id);
}
