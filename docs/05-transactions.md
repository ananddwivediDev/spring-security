# 05 · Transactions (`@Transactional`)

**Code:** [`TransactionDemoService`](../src/main/java/com/interview/spring/data/service/TransactionDemoService.java), [`AuditService`](../src/main/java/com/interview/spring/data/service/AuditService.java), test [`TransactionDemoServiceTest`](../src/test/java/com/interview/spring/data/TransactionDemoServiceTest.java)
**Try it (public):** `POST /api/demo/tx/{scenario}` with `uncheckedException`, `checkedException`, `checkedWithRollbackFor`, `requiresNew`, `required` or `selfInvocation`. The response shows how many rows survived.

---

### Q1. How does `@Transactional` work internally?
Spring wraps the bean in a **proxy** (AOP). The proxy's `TransactionInterceptor` asks the `PlatformTransactionManager` (here `JpaTransactionManager`) to begin a transaction, calls your method, then **commits** or **rolls back** depending on the outcome. The transaction is bound to the current **thread** (`TransactionSynchronizationManager`).

### Q2. Which exceptions cause a rollback?
By default only **unchecked** ones: `RuntimeException` and `Error`. **Checked exceptions commit!**
Change it with `@Transactional(rollbackFor = Exception.class)` or `noRollbackFor = ...`.

| Scenario | Rows kept |
|---|---|
| `uncheckedException` | 0 (rolled back) |
| `checkedException` | **1 (committed!)** |
| `checkedWithRollbackFor` | 0 |

### Q3. Why does `@Transactional` sometimes not work? (Very common question)
1. **Self-invocation**: `this.method()` inside the same class bypasses the proxy, so there's no transaction. Hands-on: `selfInvocation`, where the row survives even though an exception was thrown.
2. The method is **not public** (proxy-based AOP only advises public methods before Spring 6; even now, prefer public).
3. The class isn't a Spring bean (created with `new`).
4. The exception is **caught** inside the method and not rethrown.
5. A checked exception without `rollbackFor`.
6. The wrong transaction manager when there are multiple data sources.
7. A `final` class or method (CGLIB can't override it).

Fixes for self-invocation: move the method to another bean (as `AuditService` does), inject the bean into itself lazily, use `TransactionTemplate`, or use AspectJ weaving.

### Q4. Propagation types?
| Propagation | If a transaction exists | If none exists |
|---|---|---|
| **REQUIRED** (default) | join it | create new |
| **REQUIRES_NEW** | suspend it, create new | create new |
| SUPPORTS | join | run without |
| NOT_SUPPORTED | suspend, run without | run without |
| MANDATORY | join | throw exception |
| NEVER | throw exception | run without |
| NESTED | savepoint inside the existing one | create new |

Hands-on: `requiresNew` keeps the inner audit row although the outer transaction fails (typical for **audit logs**). `required` rolls back both.

### Q5. What is `UnexpectedRollbackException`?
An inner REQUIRED method throws, so the shared transaction is marked **rollback-only**. The outer method catches the exception and tries to commit, and Spring throws `UnexpectedRollbackException`. Use REQUIRES_NEW for the inner method if it should be independent.

### Q6. Isolation levels and the problems they prevent?
| Level | Dirty read | Non-repeatable read | Phantom read |
|---|---|---|---|
| READ_UNCOMMITTED | possible | possible | possible |
| READ_COMMITTED (default for Postgres, Oracle, SQL Server) | ✗ | possible | possible |
| REPEATABLE_READ (MySQL InnoDB default) | ✗ | ✗ | possible* |
| SERIALIZABLE | ✗ | ✗ | ✗ |
Set it with `@Transactional(isolation = Isolation.SERIALIZABLE)`. Higher isolation means more locking and less concurrency.

### Q7. `readOnly = true`?
A hint: Hibernate sets FlushMode MANUAL (no dirty checking or flush, so it's faster and uses less memory), and some drivers route the query to read replicas. `EmployeeService` is read-only at class level and overrides that on write methods.

### Q8. `timeout`?
`@Transactional(timeout = 5)` rolls back if the transaction runs longer than 5 seconds.

### Q9. Where should `@Transactional` go: controller, service or repository?
On the **service layer**, which defines the business unit of work (several repository calls that must succeed or fail together). Spring Data repository methods are already transactional individually.

### Q10. Programmatic transactions?
`TransactionTemplate.execute(status -> {...})`, or `PlatformTransactionManager` directly. Useful for fine-grained control or to avoid the self-invocation problem.

### Q11. Distributed transactions across microservices?
Two-phase commit (XA) is rarely used. Prefer the **Saga pattern** (a sequence of local transactions with compensating actions, orchestrated or choreographed via events), the **Transactional Outbox** pattern, and idempotent consumers.

### Q12. `@Transactional` on a test method?
In Spring tests it rolls back after each test by default (`@DataJpaTest` is transactional). That's why `TransactionDemoServiceTest` is **not** transactional: we want real commits and rollbacks.
