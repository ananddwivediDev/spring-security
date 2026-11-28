package com.interview.spring.web;

import com.interview.spring.data.repository.EmployeeRepository.EmployeeSummary;
import com.interview.spring.data.service.EmployeeService;
import com.interview.spring.web.dto.EmployeeDtos.DepartmentResponse;
import com.interview.spring.web.dto.EmployeeDtos.EmployeeRequest;
import com.interview.spring.web.dto.EmployeeDtos.EmployeeResponse;
import com.interview.spring.web.dto.EmployeeDtos.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.math.BigDecimal;
import java.net.URI;
import java.util.List;
import java.util.Map;

/**
 * TOPIC: RESTful CRUD API.
 *
 * <ul>
 *   <li>Resource-oriented URLs + HTTP verbs: GET (read), POST (create, 201 + Location), PUT (replace),
 *       DELETE (204 No Content).</li>
 *   <li>{@code @RestController} = @Controller + @ResponseBody (return values written as JSON by Jackson).</li>
 *   <li>URI versioning: /api/v1/... (alternatives: header, media type, request param).</li>
 *   <li>Pagination & sorting with Pageable: {@code ?page=0&size=5&sort=salary,desc}.</li>
 *   <li>Security: GET needs USER/ADMIN, POST/PUT need ADMIN (URL rules), DELETE uses @PreAuthorize.</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/v1/employees")
@Tag(name = "03 REST + JPA - employees (login required)")
public class EmployeeController {

    private final EmployeeService service;

    public EmployeeController(EmployeeService service) {
        this.service = service;
    }

    @Operation(summary = "List employees with pagination and sorting, e.g. ?page=0&size=5&sort=salary,desc")
    @GetMapping
    public PageResponse<EmployeeResponse> list(
            @PageableDefault(size = 5, sort = "id", direction = Sort.Direction.ASC) Pageable pageable) {
        return service.findAll(pageable);
    }

    @Operation(summary = "Get one employee (cached after first call - check /api/demo/aop/stats timings)")
    @GetMapping("/{id}")
    public EmployeeResponse get(@PathVariable("id") Long id) {
        return service.findById(id);
    }

    @Operation(summary = "Create (ADMIN). Validation errors return 400 with field messages")
    @PostMapping
    public ResponseEntity<EmployeeResponse> create(@Valid @RequestBody EmployeeRequest request) {
        EmployeeResponse created = service.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}")
                .buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @Operation(summary = "Update (ADMIN). Watch the version field increase (optimistic locking)")
    @PutMapping("/{id}")
    public EmployeeResponse update(@PathVariable("id") Long id, @Valid @RequestBody EmployeeRequest request) {
        return service.update(id, request);
    }

    @Operation(summary = "Delete (ADMIN via @PreAuthorize). As 'user' you get 403")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "JPQL search by name (case-insensitive LIKE)")
    @GetMapping("/search")
    public List<EmployeeResponse> search(@RequestParam("q") String q) {
        return service.search(q);
    }

    @Operation(summary = "Derived query: findBySalaryGreaterThanOrderBySalaryDesc")
    @GetMapping("/high-earners")
    public List<EmployeeResponse> highEarners(@RequestParam(name = "min", defaultValue = "100000") BigDecimal min) {
        return service.highEarners(min);
    }

    @Operation(summary = "Same filter with a native SQL query")
    @GetMapping("/high-earners/native")
    public List<EmployeeResponse> highEarnersNative(
            @RequestParam(name = "min", defaultValue = "100000") BigDecimal min) {
        return service.highEarnersNative(min);
    }

    @Operation(summary = "Derived query with Top3 + OrderBy")
    @GetMapping("/top3")
    public List<EmployeeResponse> top3() {
        return service.top3();
    }

    @Operation(summary = "Paged derived query on a nested property: department.name")
    @GetMapping("/by-department/{name}")
    public PageResponse<EmployeeResponse> byDepartment(@PathVariable("name") String name,
                                                      @PageableDefault(size = 5) Pageable pageable) {
        return service.findByDepartment(name, pageable);
    }

    @Operation(summary = "Interface projection: only name, email, salary are selected")
    @GetMapping("/by-department/{name}/summaries")
    public List<EmployeeSummary> summaries(@PathVariable("name") String name) {
        return service.summaries(name);
    }

    @Operation(summary = "Bulk @Modifying update (ADMIN): raise salaries of a department by percent")
    @PostMapping("/raise")
    public Map<String, Object> raise(@RequestParam("department") String department,
                                     @RequestParam("percent") int percent) {
        int updated = service.giveRaise(department, percent);
        return Map.of("department", department, "percent", percent, "rowsUpdated", updated);
    }

    @Operation(summary = "All departments with employee counts")
    @GetMapping("/departments")
    public List<DepartmentResponse> departments() {
        return service.departments();
    }
}
