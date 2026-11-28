package com.interview.spring.web;

import com.interview.spring.data.service.NPlusOneDemoService;
import com.interview.spring.data.service.TransactionDemoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Public hands-on endpoints for @Transactional rules and the N+1 problem.
 */
@RestController
@RequestMapping("/api/demo")
@Tag(name = "04 JPA & Transactions demos (public)")
public class JpaTransactionDemoController {

    private final TransactionDemoService tx;
    private final NPlusOneDemoService nPlusOne;

    public JpaTransactionDemoController(TransactionDemoService tx, NPlusOneDemoService nPlusOne) {
        this.tx = tx;
        this.nPlusOne = nPlusOne;
    }

    @Operation(summary = "Run a @Transactional scenario and see how many rows survived")
    @PostMapping("/tx/{scenario}")
    public Map<String, Object> runScenario(
            @Parameter(description = "uncheckedException | checkedException | checkedWithRollbackFor | "
                    + "requiresNew | required | selfInvocation")
            @PathVariable("scenario") String scenario) {
        String marker = "TX-" + UUID.randomUUID().toString().substring(0, 8);
        String error = null;
        try {
            switch (scenario) {
                case "uncheckedException" -> tx.uncheckedException(marker);
                case "checkedException" -> tx.checkedException(marker);
                case "checkedWithRollbackFor" -> tx.checkedWithRollbackFor(marker);
                case "requiresNew" -> tx.outerFailsInnerRequiresNew(marker);
                case "required" -> tx.outerFailsInnerRequired(marker);
                case "selfInvocation" -> tx.selfInvocation(marker);
                default -> throw new IllegalArgumentException("Unknown scenario: " + scenario);
            }
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            error = e.getClass().getSimpleName() + ": " + e.getMessage();
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("scenario", scenario);
        result.put("exceptionThrown", error);
        result.put("rowsSavedBeforeException", scenario.equals("requiresNew") || scenario.equals("required") ? 2 : 1);
        result.put("rowsThatSurvived", tx.countRows(marker));
        return result;
    }

    @Operation(summary = "N+1 problem: count SQL statements for lazy loading vs JOIN FETCH")
    @GetMapping("/jpa/n-plus-one")
    public Map<String, Object> nPlusOne() {
        return nPlusOne.compare();
    }
}
