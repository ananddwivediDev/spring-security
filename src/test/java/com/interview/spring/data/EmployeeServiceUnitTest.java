package com.interview.spring.data;

import com.interview.spring.data.repository.DepartmentRepository;
import com.interview.spring.data.repository.EmployeeRepository;
import com.interview.spring.data.service.EmployeeService;
import com.interview.spring.web.dto.EmployeeDtos.EmployeeRequest;
import com.interview.spring.web.exception.DuplicateResourceException;
import com.interview.spring.web.exception.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * TOPIC: plain unit test with Mockito - NO Spring context, runs in milliseconds.
 * Constructor injection makes this trivial: just pass mocks to the constructor (@InjectMocks does it).
 */
@ExtendWith(MockitoExtension.class)
class EmployeeServiceUnitTest {

    @Mock
    private EmployeeRepository employees;

    @Mock
    private DepartmentRepository departments;

    @InjectMocks
    private EmployeeService service;

    private final EmployeeRequest request = new EmployeeRequest("EMP-500", "Unit Test", "unit@test.com",
            new BigDecimal("50000"), LocalDate.of(2024, 1, 1), "Engineering");

    @Test
    void createRejectsDuplicateEmail() {
        when(employees.existsByEmail("unit@test.com")).thenReturn(true);

        assertThatThrownBy(() -> service.create(request)).isInstanceOf(DuplicateResourceException.class);
        verify(employees, never()).save(any());
    }

    @Test
    void createFailsForUnknownDepartment() {
        when(employees.existsByEmail("unit@test.com")).thenReturn(false);
        when(employees.findByCode("EMP-500")).thenReturn(Optional.empty());
        when(departments.findByNameIgnoreCase("Engineering")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Department");
    }

    @Test
    void findByIdNotFound() {
        when(employees.findByIdWithDepartment(42L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(42L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void raiseValidatesPercent() {
        assertThatThrownBy(() -> service.giveRaise("HR", 90)).isInstanceOf(IllegalArgumentException.class);
    }
}
