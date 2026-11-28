package com.interview.spring.actuator;

import com.interview.spring.data.repository.DepartmentRepository;
import org.springframework.boot.actuate.info.Info;
import org.springframework.boot.actuate.info.InfoContributor;
import org.springframework.stereotype.Component;

import java.util.Map;

/** TOPIC: adding custom data to GET /actuator/info (besides the info.* properties in application.yml). */
@Component
public class AppInfoContributor implements InfoContributor {

    private final DepartmentRepository departments;

    public AppInfoContributor(DepartmentRepository departments) {
        this.departments = departments;
    }

    @Override
    public void contribute(Info.Builder builder) {
        builder.withDetail("stats", Map.of("departments", departments.count()));
        builder.withDetail("topics", "IoC, REST, JPA, Transactions, Security/JWT, AOP, Cache, Async, Actuator, Tests");
    }
}
