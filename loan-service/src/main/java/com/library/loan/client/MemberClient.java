package com.library.loan.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "member-service")     // the name in Eureka, no host or port
public interface MemberClient {

    record MemberInfo(Long id, boolean active) { }

    @GetMapping("/api/members/{id}")
    MemberInfo getMember(@PathVariable("id") Long id);
}
