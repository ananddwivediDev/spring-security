package com.interview.spring.data.service;

import com.interview.spring.data.entity.AuditLog;
import com.interview.spring.data.repository.AuditLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * TOPIC: @Transactional behaviour that interviewers love to ask about.
 * Every scenario writes an AuditLog row tagged with a marker, then we count how many rows SURVIVED.
 * Run them via POST /api/tx/{scenario} or see TransactionDemoServiceTest.
 *
 * <table>
 *   <tr><th>scenario</th><th>what happens</th><th>rows kept</th></tr>
 *   <tr><td>uncheckedException</td><td>RuntimeException -> rollback</td><td>0</td></tr>
 *   <tr><td>checkedException</td><td>checked Exception -> COMMIT (default rule!)</td><td>1</td></tr>
 *   <tr><td>checkedWithRollbackFor</td><td>rollbackFor = Exception.class -> rollback</td><td>0</td></tr>
 *   <tr><td>requiresNew</td><td>outer rolls back, inner REQUIRES_NEW already committed</td><td>1 of 2</td></tr>
 *   <tr><td>required</td><td>inner joins outer, both roll back</td><td>0 of 2</td></tr>
 *   <tr><td>selfInvocation</td><td>this.method() bypasses the proxy -> NO transaction -> no rollback</td><td>1</td></tr>
 * </table>
 */
@Service
public class TransactionDemoService {

    private final AuditLogRepository logs;
    private final AuditService auditService;

    public TransactionDemoService(AuditLogRepository logs, AuditService auditService) {
        this.logs = logs;
        this.auditService = auditService;
    }

    @Transactional
    public void uncheckedException(String marker) {
        logs.save(new AuditLog(marker + " unchecked"));
        throw new IllegalStateException("RuntimeException -> transaction rolled back");
    }

    @Transactional
    public void checkedException(String marker) throws Exception {
        logs.save(new AuditLog(marker + " checked"));
        throw new Exception("Checked exception -> transaction COMMITTED by default");
    }

    @Transactional(rollbackFor = Exception.class)
    public void checkedWithRollbackFor(String marker) throws Exception {
        logs.save(new AuditLog(marker + " checked-rollbackFor"));
        throw new Exception("Checked exception + rollbackFor=Exception.class -> rolled back");
    }

    @Transactional
    public void outerFailsInnerRequiresNew(String marker) {
        logs.save(new AuditLog(marker + " outer"));
        auditService.logInNewTransaction(marker + " inner-requires-new");   // commits independently
        throw new IllegalStateException("outer fails after inner REQUIRES_NEW committed");
    }

    @Transactional
    public void outerFailsInnerRequired(String marker) {
        logs.save(new AuditLog(marker + " outer"));
        auditService.logInSameTransaction(marker + " inner-required");      // same transaction
        throw new IllegalStateException("outer fails, inner REQUIRED is rolled back too");
    }

    /**
     * NOT transactional itself. It calls a @Transactional method on "this" - a plain Java call that does
     * NOT pass through the Spring proxy, so no transaction is started and nothing is rolled back.
     * Fixes: move the method to another bean, inject self (lazy), or use TransactionTemplate.
     */
    public void selfInvocation(String marker) {
        this.uncheckedException(marker);
    }

    @Transactional
    public boolean isTransactionActiveInside() {
        return TransactionSynchronizationManager.isActualTransactionActive();
    }

    public long countRows(String marker) {
        return logs.countByMessageStartingWith(marker);
    }
}
