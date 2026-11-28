package com.interview.spring.web.dto;

import com.interview.spring.web.validation.ValidEmployeeCode;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Page;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Function;

/**
 * TOPIC: DTOs (Data Transfer Objects) as Java records + Bean Validation.
 *
 * <p>Why DTOs instead of returning entities? Hide internal fields, avoid lazy-loading / infinite recursion
 * problems during JSON serialization, decouple API contract from the DB schema, and validate input.
 */
public final class EmployeeDtos {

    private EmployeeDtos() {
    }

    /** Request body for create / update. Validated with @Valid in the controller. */
    public record EmployeeRequest(
            @NotBlank @ValidEmployeeCode String code,                       // custom constraint
            @NotBlank @Size(max = 100) String name,
            @NotBlank @Email String email,
            @NotNull @Positive @DecimalMax("10000000") BigDecimal salary,
            @NotNull @PastOrPresent LocalDate joiningDate,
            @NotBlank String departmentName) {
    }

    public record EmployeeResponse(
            Long id,
            String code,
            String name,
            String email,
            BigDecimal salary,
            LocalDate joiningDate,
            String departmentName,
            Long version) {
    }

    public record DepartmentResponse(Long id, String name, String location, long employeeCount) {
    }

    /**
     * Stable JSON shape for paginated results (instead of serializing Spring's PageImpl directly).
     */
    public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages,
                                  boolean last) {

        public static <E, T> PageResponse<T> from(Page<E> page, Function<E, T> mapper) {
            return new PageResponse<>(page.getContent().stream().map(mapper).toList(), page.getNumber(),
                    page.getSize(), page.getTotalElements(), page.getTotalPages(), page.isLast());
        }
    }
}
