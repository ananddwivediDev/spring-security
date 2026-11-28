package com.interview.spring.data.repository;

import com.interview.spring.data.entity.Employee;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * TOPIC: Spring Data JPA repositories - every way to define a query.
 *
 * <p>JpaRepository gives save, findById, findAll(Pageable/Sort), deleteById, count, existsById, flush ...
 * The implementation is generated at runtime (a proxy around SimpleJpaRepository).
 */
public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    // ---------- 1. Derived queries: SQL generated from the method name ----------
    Optional<Employee> findByCode(String code);

    boolean existsByEmail(String email);

    long countByDepartmentName(String departmentName);           // property path: department.name

    List<Employee> findBySalaryGreaterThanOrderBySalaryDesc(BigDecimal minSalary);

    Page<Employee> findByDepartmentName(String departmentName, Pageable pageable);

    List<Employee> findTop3ByOrderBySalaryDesc();

    // ---------- 2. JPQL with @Query (entity names, not table names) ----------
    @Query("select e from Employee e where lower(e.name) like lower(concat('%', :q, '%'))")
    List<Employee> search(@Param("q") String query);

    // ---------- 3. Native SQL (table / column names) ----------
    @Query(value = "select * from employees where salary >= :min order by salary desc", nativeQuery = true)
    List<Employee> findWithSalaryAtLeastNative(@Param("min") BigDecimal min);

    // ---------- 4. Interface-based projection: selects only the needed columns ----------
    List<EmployeeSummary> findByDepartmentNameOrderByNameAsc(String departmentName);

    // ---------- 5. Fixing N+1: load the department in the SAME query ----------
    @EntityGraph(attributePaths = "department")
    @Query("select e from Employee e")
    List<Employee> findAllWithDepartment();

    @Query("select e from Employee e join fetch e.department where e.id = :id")
    Optional<Employee> findByIdWithDepartment(@Param("id") Long id);

    // ---------- 6. Bulk update: @Modifying (needs a transaction; bypasses the persistence context) ----------
    @Modifying(clearAutomatically = true)
    @Query("update Employee e set e.salary = e.salary * :factor "
            + "where e.department.id = (select d.id from Department d where d.name = :dept)")
    int applyRaise(@Param("dept") String departmentName, @Param("factor") BigDecimal factor);

    /** Closed interface projection. */
    interface EmployeeSummary {
        String getName();

        String getEmail();

        BigDecimal getSalary();
    }
}
