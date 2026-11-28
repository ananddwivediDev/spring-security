package com.interview.spring.data.service;

import com.interview.spring.data.entity.AuditLog;
import com.interview.spring.data.repository.AuditLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Separate bean on purpose: REQUIRES_NEW only works when the call goes through the Spring proxy,
 * i.e. from ANOTHER bean (see TransactionDemoService#outerFailsInnerRequiresNew).
 */
@Service
public class AuditService {

    private final AuditLogRepository logs;

    public AuditService(AuditLogRepository logs) {
        this.logs = logs;
    }

    /** Suspends the caller's transaction and commits in its OWN transaction, even if the caller rolls back. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logInNewTransaction(String message) {
        logs.save(new AuditLog(message));
    }

    /** Joins the caller's transaction (default REQUIRED): rolled back together with the caller. */
    @Transactional(propagation = Propagation.REQUIRED)
    public void logInSameTransaction(String message) {
        logs.save(new AuditLog(message));
    }
}
