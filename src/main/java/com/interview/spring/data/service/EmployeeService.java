package com.interview.spring.data.service;

import com.interview.spring.aop.LogExecutionTime;
import com.interview.spring.data.entity.Department;
import com.interview.spring.data.entity.Employee;
import com.interview.spring.data.repository.DepartmentRepository;
import com.interview.spring.data.repository.EmployeeRepository;
import com.interview.spring.data.repository.EmployeeRepository.EmployeeSummary;
import com.interview.spring.web.dto.EmployeeDtos.DepartmentResponse;
import com.interview.spring.web.dto.EmployeeDtos.EmployeeRequest;
import com.interview.spring.web.dto.EmployeeDtos.EmployeeResponse;
import com.interview.spring.web.dto.EmployeeDtos.PageResponse;
import com.interview.spring.web.exception.DuplicateResourceException;
import com.interview.spring.web.exception.ResourceNotFoundException;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * TOPIC: service layer - business logic, transactions, caching, DTO mapping.
 *
 * <ul>
 *   <li>{@code @Transactional(readOnly = true)} at class level: every method runs in a read-only transaction
 *       (Hibernate skips dirty checking/flush). Write methods override with plain {@code @Transactional}.</li>
 *   <li>Entities are mapped to DTOs INSIDE the transaction, so lazy associations can still be loaded
 *       (open-in-view is disabled).</li>
 *   <li>Dirty checking: in {@link #update} we only call setters - no explicit save() needed; Hibernate
 *       flushes the changes at commit.</li>
 * </ul>
 */
@Service
@Transactional(readOnly = true)
public class EmployeeService {

    private final EmployeeRepository employees;
    private final DepartmentRepository departments;

    public EmployeeService(EmployeeRepository employees, DepartmentRepository departments) {
        this.employees = employees;
        this.departments = departments;
    }

    @LogExecutionTime
    public PageResponse<EmployeeResponse> findAll(Pageable pageable) {
        return PageResponse.from(employees.findAll(pageable), this::toResponse);
    }

    /** First call hits the DB, later calls for the same id come from the "employees" cache.
     *  (#p0 = first parameter; "#id" also works when compiled with -parameters, which Boot enables.) */
    @Cacheable(cacheNames = "employees", key = "#p0")
    @LogExecutionTime
    public EmployeeResponse findById(Long id) {
        return employees.findByIdWithDepartment(id)
                .map(this::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", id));
    }

    public PageResponse<EmployeeResponse> findByDepartment(String department, Pageable pageable) {
        return PageResponse.from(employees.findByDepartmentName(department, pageable), this::toResponse);
    }

    public List<EmployeeResponse> search(String query) {
        return employees.search(query).stream().map(this::toResponse).toList();
    }

    public List<EmployeeResponse> highEarners(BigDecimal minSalary) {
        return employees.findBySalaryGreaterThanOrderBySalaryDesc(minSalary).stream().map(this::toResponse).toList();
    }

    public List<EmployeeResponse> highEarnersNative(BigDecimal minSalary) {
        return employees.findWithSalaryAtLeastNative(minSalary).stream().map(this::toResponse).toList();
    }

    public List<EmployeeSummary> summaries(String department) {
        return employees.findByDepartmentNameOrderByNameAsc(department);
    }

    public List<EmployeeResponse> top3() {
        return employees.findTop3ByOrderBySalaryDesc().stream().map(this::toResponse).toList();
    }

    public List<DepartmentResponse> departments() {
        return departments.findAll().stream()
                .map(d -> new DepartmentResponse(d.getId(), d.getName(), d.getLocation(),
                        employees.countByDepartmentName(d.getName())))
                .toList();
    }

    @Transactional
    @LogExecutionTime
    public EmployeeResponse create(EmployeeRequest request) {
        if (employees.existsByEmail(request.email())) {
            throw new DuplicateResourceException("Email already used: " + request.email());
        }
        if (employees.findByCode(request.code()).isPresent()) {
            throw new DuplicateResourceException("Employee code already used: " + request.code());
        }
        Department department = findDepartment(request.departmentName());
        Employee employee = new Employee(request.code(), request.name(), request.email(), request.salary(),
                request.joiningDate());
        department.addEmployee(employee);
        return toResponse(employees.save(employee));
    }

    /** @CachePut always runs the method and puts the new value in the cache. */
    @Transactional
    @CachePut(cacheNames = "employees", key = "#p0")
    public EmployeeResponse update(Long id, EmployeeRequest request) {
        Employee employee = employees.findById(id).orElseThrow(() -> new ResourceNotFoundException("Employee", id));
        employee.setCode(request.code());
        employee.setName(request.name());
        employee.setEmail(request.email());
        employee.setSalary(request.salary());
        employee.setJoiningDate(request.joiningDate());
        employee.setDepartment(findDepartment(request.departmentName()));
        employees.flush();                              // flush now so the new @Version is in the response
        return toResponse(employee);                    // no save() needed: dirty checking
    }

    @Transactional
    @CacheEvict(cacheNames = "employees", key = "#p0")
    public void delete(Long id) {
        if (!employees.existsById(id)) {
            throw new ResourceNotFoundException("Employee", id);
        }
        employees.deleteById(id);
    }

    /** Bulk JPQL update; evicts the whole cache because many rows changed. */
    @Transactional
    @CacheEvict(cacheNames = "employees", allEntries = true)
    public int giveRaise(String department, int percent) {
        if (percent <= 0 || percent > 50) {
            throw new IllegalArgumentException("percent must be between 1 and 50");
        }
        BigDecimal factor = BigDecimal.ONE.add(BigDecimal.valueOf(percent).divide(BigDecimal.valueOf(100), 4,
                RoundingMode.HALF_UP));
        return employees.applyRaise(department, factor);
    }

    private Department findDepartment(String name) {
        return departments.findByNameIgnoreCase(name)
                .orElseThrow(() -> new ResourceNotFoundException("Department", name));
    }

    private EmployeeResponse toResponse(Employee e) {
        return new EmployeeResponse(e.getId(), e.getCode(), e.getName(), e.getEmail(), e.getSalary(),
                e.getJoiningDate(), e.getDepartment().getName(), e.getVersion());
    }
}
