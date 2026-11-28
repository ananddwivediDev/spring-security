package com.interview.spring.actuator;

import com.interview.spring.data.repository.EmployeeRepository;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

/**
 * TOPIC: custom Actuator health check. Appears in GET /actuator/health under "employeeData"
 * (bean name minus the "HealthIndicator" suffix). Overall status is DOWN if any indicator is DOWN -
 * Kubernetes liveness/readiness probes use /actuator/health/liveness and /readiness.
 */
@Component
public class EmployeeDataHealthIndicator implements HealthIndicator {

    private final EmployeeRepository employees;

    public EmployeeDataHealthIndicator(EmployeeRepository employees) {
        this.employees = employees;
    }

    @Override
    public Health health() {
        try {
            long count = employees.count();
            return (count > 0 ? Health.up() : Health.down())
                    .withDetail("employees", count)
                    .withDetail("message", count > 0 ? "Seed data present" : "No employees found")
                    .build();
        } catch (RuntimeException e) {
            return Health.down(e).build();
        }
    }
}
