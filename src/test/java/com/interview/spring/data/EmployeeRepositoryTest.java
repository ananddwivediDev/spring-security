package com.interview.spring.data;

import com.interview.spring.data.entity.Department;
import com.interview.spring.data.entity.Employee;
import com.interview.spring.data.repository.DepartmentRepository;
import com.interview.spring.data.repository.EmployeeRepository;
import com.interview.spring.data.repository.EmployeeRepository.EmployeeSummary;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * TOPIC: slice test with {@code @DataJpaTest} - only JPA components (entities, repositories, EntityManager)
 * plus an in-memory database. Every test runs in a transaction that is ROLLED BACK at the end.
 */
@DataJpaTest
@Import(JpaAuditingConfig.class)      // auditing config is a normal @Configuration, so import it explicitly
class EmployeeRepositoryTest {

    @Autowired
    private EmployeeRepository employees;

    @Autowired
    private DepartmentRepository departments;

    @Autowired
    private TestEntityManager em;

    @BeforeEach
    void setUp() {
        Department qa = departments.save(new Department("QA", "Chennai"));
        Department ops = departments.save(new Department("Ops", "Noida"));
        save(qa, "EMP-101", "Anita Joshi", "anita@t.com", "90000");
        save(qa, "EMP-102", "Manish Gupta", "manish@t.com", "120000");
        save(ops, "EMP-103", "Deepak Jain", "deepak@t.com", "150000");
        em.flush();
        em.clear();
    }

    @Test
    void derivedQueries() {
        assertThat(employees.findByCode("EMP-102").orElseThrow().getName()).isEqualTo("Manish Gupta");
        assertThat(employees.existsByEmail("anita@t.com")).isTrue();
        assertThat(employees.countByDepartmentName("QA")).isEqualTo(2);
        assertThat(employees.findBySalaryGreaterThanOrderBySalaryDesc(new BigDecimal("100000")))
                .extracting(Employee::getCode).containsExactly("EMP-103", "EMP-102");
        assertThat(employees.findTop3ByOrderBySalaryDesc()).hasSize(3);
    }

    @Test
    void pagingAndSorting() {
        Page<Employee> page = employees.findByDepartmentName("QA", PageRequest.of(0, 1, Sort.by("name")));
        assertThat(page.getTotalElements()).isEqualTo(2);
        assertThat(page.getTotalPages()).isEqualTo(2);
        assertThat(page.getContent()).extracting(Employee::getName).containsExactly("Anita Joshi");
    }

    @Test
    void jpqlNativeAndProjection() {
        assertThat(employees.search("JAIN")).extracting(Employee::getCode).containsExactly("EMP-103");
        assertThat(employees.findWithSalaryAtLeastNative(new BigDecimal("120000"))).hasSize(2);
        List<EmployeeSummary> summaries = employees.findByDepartmentNameOrderByNameAsc("QA");
        assertThat(summaries).extracting(EmployeeSummary::getName).containsExactly("Anita Joshi", "Manish Gupta");
    }

    @Test
    void entityGraphLoadsDepartmentEagerly() {
        List<Employee> all = employees.findAllWithDepartment();
        em.clear();   // detach: accessing a lazy proxy now would fail, but the department was fetched already
        assertThat(all).allSatisfy(e -> assertThat(e.getDepartment().getName()).isNotBlank());
    }

    @Test
    void bulkUpdate() {
        int updated = employees.applyRaise("QA", new BigDecimal("1.10"));
        assertThat(updated).isEqualTo(2);
        assertThat(employees.findByCode("EMP-101").orElseThrow().getSalary()).isEqualByComparingTo("99000");
    }

    @Test
    void auditingAndVersion() {
        Employee e = employees.findByCode("EMP-101").orElseThrow();
        assertThat(e.getCreatedAt()).isNotNull();
        assertThat(e.getCreatedBy()).isEqualTo("system");
        assertThat(e.getVersion()).isZero();
    }

    private void save(Department dept, String code, String name, String email, String salary) {
        Employee e = new Employee(code, name, email, new BigDecimal(salary), LocalDate.of(2020, 1, 1));
        dept.addEmployee(e);
        employees.save(e);
    }
}
