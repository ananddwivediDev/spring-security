package com.interview.spring;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Entry point.
 *
 * <p>{@code @SpringBootApplication} = {@code @SpringBootConfiguration} + {@code @EnableAutoConfiguration}
 * + {@code @ComponentScan} (of this package and sub-packages).
 *
 * <p>Run it, then open:
 * <ul>
 *   <li>http://localhost:8080/swagger-ui.html  - try every endpoint in the browser</li>
 *   <li>http://localhost:8080/h2-console       - look at the tables (JDBC URL jdbc:h2:mem:interviewdb, user sa)</li>
 *   <li>http://localhost:8080/actuator/health  - health check</li>
 * </ul>
 * Users: admin / admin123 (ADMIN, USER) and user / user123 (USER).
 */
@SpringBootApplication
@ConfigurationPropertiesScan   // registers every @ConfigurationProperties class (see core/AppProperties)
@EnableCaching                 // enables @Cacheable / @CacheEvict (see cache package)
@EnableAsync                   // enables @Async (see async package)
@EnableScheduling              // enables @Scheduled (see async/ScheduledJobs)
public class SpringInterviewApplication {

    public static void main(String[] args) {
        SpringApplication.run(SpringInterviewApplication.class, args);
    }
}
