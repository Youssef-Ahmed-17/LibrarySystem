package com.library.loan.aspect;

import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Aspect
@Component
public class AuditAspect {

    private static final Logger log = LoggerFactory.getLogger(AuditAspect.class);

    @Pointcut("execution(* com.library.loan.service.LoanService.borrow(..)) || "
            + "execution(* com.library.loan.service.LoanService.returnBook(..))")
    public void changes() { }

    @AfterReturning(pointcut = "changes()", returning = "result")
    public void success(JoinPoint joinPoint, Object result) {
        log.info("AUDIT user={} action={} result={}", user(), joinPoint.getSignature().getName(), result);
    }

    @AfterThrowing(pointcut = "changes()", throwing = "error")
    public void failure(JoinPoint joinPoint, Exception error) {
        log.warn("AUDIT user={} action={} failed: {}", user(), joinPoint.getSignature().getName(), error.getMessage());
    }

    private String user() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }
}
