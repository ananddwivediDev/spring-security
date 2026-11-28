package com.interview.spring.data;

import com.interview.spring.data.service.TransactionDemoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Proves the @Transactional rules described in TransactionDemoService.
 * (No @Transactional on this test class - otherwise the test's own transaction would change the behaviour.)
 */
@SpringBootTest
@AutoConfigureMockMvc   // same annotations as the other @SpringBootTest classes -> one cached, shared context
class TransactionDemoServiceTest {

    @Autowired
    private TransactionDemoService tx;

    @Test
    void runtimeExceptionRollsBack() {
        String m = marker();
        assertThatThrownBy(() -> tx.uncheckedException(m)).isInstanceOf(IllegalStateException.class);
        assertThat(tx.countRows(m)).isZero();
    }

    @Test
    void checkedExceptionCommitsByDefault() {
        String m = marker();
        assertThatThrownBy(() -> tx.checkedException(m)).isInstanceOf(Exception.class);
        assertThat(tx.countRows(m)).isEqualTo(1);
    }

    @Test
    void rollbackForMakesCheckedExceptionRollBack() {
        String m = marker();
        assertThatThrownBy(() -> tx.checkedWithRollbackFor(m)).isInstanceOf(Exception.class);
        assertThat(tx.countRows(m)).isZero();
    }

    @Test
    void requiresNewSurvivesOuterRollback() {
        String m = marker();
        assertThatThrownBy(() -> tx.outerFailsInnerRequiresNew(m)).isInstanceOf(IllegalStateException.class);
        assertThat(tx.countRows(m)).isEqualTo(1);    // only the inner REQUIRES_NEW row
    }

    @Test
    void requiredJoinsOuterAndRollsBackTogether() {
        String m = marker();
        assertThatThrownBy(() -> tx.outerFailsInnerRequired(m)).isInstanceOf(IllegalStateException.class);
        assertThat(tx.countRows(m)).isZero();
    }

    @Test
    void selfInvocationBypassesTheProxy() {
        String m = marker();
        assertThatThrownBy(() -> tx.selfInvocation(m)).isInstanceOf(IllegalStateException.class);
        assertThat(tx.countRows(m)).isEqualTo(1);    // NOT rolled back: @Transactional was ignored
    }

    @Test
    void transactionIsActiveInsideTransactionalMethod() {
        assertThat(tx.isTransactionActiveInside()).isTrue();
    }

    private static String marker() {
        return "T-" + UUID.randomUUID();
    }
}
