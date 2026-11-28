# 04 · Spring Data JPA & Hibernate

**Code:** [`entity/`](../src/main/java/com/interview/spring/data/entity), [`EmployeeRepository`](../src/main/java/com/interview/spring/data/repository/EmployeeRepository.java), [`EmployeeService`](../src/main/java/com/interview/spring/data/service/EmployeeService.java), [`NPlusOneDemoService`](../src/main/java/com/interview/spring/data/service/NPlusOneDemoService.java), test [`EmployeeRepositoryTest`](../src/test/java/com/interview/spring/data/EmployeeRepositoryTest.java)
**Try it:** `/api/v1/employees/search?q=ra`, `/high-earners`, `/high-earners/native`, `/top3`, `/by-department/Engineering/summaries`, `GET /api/demo/jpa/n-plus-one`, H2 console at `/h2-console`

---

### Q1. JPA vs Hibernate vs Spring Data JPA?
* **JPA** (Jakarta Persistence): the *specification* (`@Entity`, `EntityManager`, JPQL)
* **Hibernate**: the most popular *implementation* (the ORM engine)
* **Spring Data JPA**: an abstraction on top that *generates repository implementations* from interfaces and adds paging, derived queries and auditing

### Q2. `CrudRepository` vs `PagingAndSortingRepository` vs `JpaRepository`?
`JpaRepository` extends both (via `ListCrudRepository`/`ListPagingAndSortingRepository`) and adds JPA specifics: `flush`, `saveAndFlush`, `deleteAllInBatch`, `getReferenceById`, and `List` return types.

### Q3. How does Spring Data create the implementation of an interface?
At startup it creates a **JDK proxy** for each repository interface, backed by `SimpleJpaRepository`. Each query method is parsed (method name → JPQL), or the `@Query` is validated. That's why a typo in a derived method name fails at startup.

### Q4. Ways to define queries?
1. **Derived from the method name**: `findBySalaryGreaterThanOrderBySalaryDesc`, `countByDepartmentName` (nested property), `existsByEmail`, `findTop3ByOrderBySalaryDesc`
2. **JPQL** `@Query("select e from Employee e where ...")`: uses entity and field names
3. **Native SQL** `@Query(value = "select * from employees ...", nativeQuery = true)`: uses table and column names, DB-specific
4. `@NamedQuery`, the **Criteria API** / **Specifications** (dynamic filters), **Querydsl**, **Query by Example**

### Q5. Projections?
* **Interface (closed)**: `EmployeeSummary { getName(); getEmail(); }`. Only those columns are selected. Try `/by-department/Engineering/summaries`.
* **Open interface**: `@Value("#{target.firstName + ' ' + target.lastName}")`
* **DTO class / record**: `select new com.x.Dto(e.name, e.email) from Employee e`
* **Dynamic**: `<T> List<T> findByName(String name, Class<T> type)`

### Q6. `save()` vs `saveAndFlush()`? When does Hibernate write to the DB?
`save()` makes the entity managed (persist) or merges it. SQL is sent at **flush** time: before commit, before a query that touches the table, or on an explicit `flush()`. `saveAndFlush()` flushes immediately. Exception: `GenerationType.IDENTITY` must INSERT immediately to get the id.

### Q7. Entity states?
**Transient** (new, unknown to Hibernate) → `persist` → **Managed** (tracked by the persistence context; changes auto-detected) → `detach`/`clear`/end of transaction → **Detached** → `merge` → managed again; `remove` → **Removed**.

### Q8. What is dirty checking?
Hibernate snapshots every managed entity. At flush it compares the snapshots and issues UPDATEs for changed fields, so **you don't need to call `save()` after modifying a managed entity** (see `EmployeeService#update`).

### Q9. First-level vs second-level cache?
* **L1** = the persistence context (one per transaction/EntityManager). It's always on, and `findById` twice in one transaction issues one SELECT.
* **L2** = shared across sessions, optional (Ehcache, Caffeine/JCache), configured per entity with `@Cache`. There's also a separate query cache.

### Q10. FetchType: LAZY vs EAGER? Defaults?
`@ManyToOne` and `@OneToOne` are **EAGER** by default; `@OneToMany` and `@ManyToMany` are **LAZY**. Best practice: make everything LAZY and fetch what you need per use case (JOIN FETCH, `@EntityGraph`, DTO projection).

### Q11. What is `LazyInitializationException`?
You accessed a lazy association after the session/transaction closed. Fixes: fetch it in the query (JOIN FETCH / `@EntityGraph`), map to a DTO inside the `@Transactional` service method (this project), or use a projection. Avoid "fixing" it with EAGER or Open-Session-In-View.

### Q12. What is Open Session In View (OSIV)? Why disable it?
Boot enables `spring.jpa.open-in-view=true` by default (with a warning). It keeps the session open until the view/JSON is rendered, so lazy loading "works" in controllers. But it holds a DB connection for the whole request and hides N+1 queries in the web layer. **This project sets it to false.**

### Q13. Explain the N+1 problem and its fixes.
Loading N parents with one query, then touching each parent's lazy collection, fires N more queries.
Fixes: `JOIN FETCH` (`DepartmentRepository#findAllWithEmployees`), `@EntityGraph(attributePaths = "department")`, `@BatchSize`/`hibernate.default_batch_fetch_size` (IN batches), or DTO projections.
**Hands-on:** `GET /api/demo/jpa/n-plus-one` measures SQL statements with Hibernate Statistics: lazy = 1 + N, join fetch = 1.

### Q14. Owning side vs inverse side (`mappedBy`)?
The owning side holds the foreign key (`Employee.department` with `@JoinColumn`). Only changes to the owning side are written to the DB. `Department.employees` has `mappedBy = "department"` (inverse) and is for navigation only, so keep both sides in sync with helper methods (`Department#addEmployee`).

### Q15. Cascade types and orphanRemoval?
`CascadeType.PERSIST, MERGE, REMOVE, REFRESH, DETACH, ALL` propagate operations from parent to child. `orphanRemoval = true` deletes a child that was removed from the collection. Use them on true compositions (Order → OrderLines), never on `@ManyToOne`.

### Q16. Optimistic vs pessimistic locking?
* **Optimistic**: `@Version` column (see `BaseEntity`). UPDATE `... WHERE id=? AND version=?`; 0 rows updated means `OptimisticLockException` (HTTP 409 here). No DB locks; best when conflicts are rare. Hands-on: PUT an employee and watch `version` increase.
* **Pessimistic**: `@Lock(LockModeType.PESSIMISTIC_WRITE)` gives `SELECT ... FOR UPDATE`, which blocks other writers.

### Q17. `@Modifying` queries?
Required for JPQL UPDATE/DELETE. They need a transaction and **bypass the persistence context**: entities already loaded become stale, so use `clearAutomatically = true` (see `applyRaise`). They also don't bump `@Version` or trigger entity listeners.

### Q18. `findById` vs `getReferenceById` (formerly `getOne`)?
`findById` hits the DB and returns `Optional`. `getReferenceById` returns a lazy **proxy** without a query (it throws `EntityNotFoundException` on first access if the row is missing). That's useful to set a foreign key without loading the parent.

### Q19. `ddl-auto` options?
`none`, `validate` (production: checks schema matches), `update`, `create`, `create-drop` (this demo). In production, use **Flyway or Liquibase** migrations with `validate`.

### Q20. JPA auditing?
`@EnableJpaAuditing` + `@EntityListeners(AuditingEntityListener.class)` + `@CreatedDate`, `@LastModifiedDate`, `@CreatedBy`, `@LastModifiedBy`. The "who" comes from an `AuditorAware` bean (here: the logged-in user from the SecurityContext). See `BaseEntity` and `JpaAuditingConfig`.

### Q21. `equals`/`hashCode` for entities?
Don't use all fields, or mutable/generated ids naively. Common safe approach: use a business key (e.g. `code`), or id-based equals that treats a null id as not equal and returns a constant `hashCode` from the class.

### Q22. How does Spring Boot configure the DataSource?
From `spring.datasource.*`, using **HikariCP** as the default connection pool (tune `spring.datasource.hikari.maximum-pool-size`). With no URL and an embedded DB on the classpath, it creates an in-memory one automatically.

### Q23. Inheritance mapping strategies?
`@MappedSuperclass` (shared fields, no table of its own; used for `BaseEntity`), `SINGLE_TABLE` (one table + discriminator; fastest), `JOINED` (normalised, uses joins), `TABLE_PER_CLASS` (one table per concrete class; UNION queries).
