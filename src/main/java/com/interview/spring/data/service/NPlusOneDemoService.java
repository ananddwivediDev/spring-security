package com.interview.spring.data.service;

import com.interview.spring.data.entity.Department;
import com.interview.spring.data.repository.DepartmentRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * TOPIC: the N+1 select problem, measured with Hibernate statistics.
 *
 * <p>Loading N departments and then touching each lazy {@code employees} collection fires 1 query for the
 * departments + N queries for the collections. JOIN FETCH (or @EntityGraph / @BatchSize) loads everything
 * in a single query.
 */
@Service
public class NPlusOneDemoService {

    private final DepartmentRepository departments;
    private final EntityManagerFactory emf;
    private final EntityManager em;

    public NPlusOneDemoService(DepartmentRepository departments, EntityManagerFactory emf, EntityManager em) {
        this.departments = departments;
        this.emf = emf;
        this.em = em;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> compare() {
        Statistics stats = emf.unwrap(SessionFactory.class).getStatistics();

        em.clear();
        stats.clear();
        List<Department> lazy = departments.findAll();
        int lazyEmployees = lazy.stream().mapToInt(d -> d.getEmployees().size()).sum();   // triggers N queries
        long lazyQueries = stats.getPrepareStatementCount();

        em.clear();
        stats.clear();
        List<Department> fetched = departments.findAllWithEmployees();
        int fetchedEmployees = fetched.stream().mapToInt(d -> d.getEmployees().size()).sum();
        long fetchJoinQueries = stats.getPrepareStatementCount();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("departments", lazy.size());
        result.put("lazyLoading: SQL statements (1 + N)", lazyQueries);
        result.put("lazyLoading: employees loaded", lazyEmployees);
        result.put("joinFetch: SQL statements", fetchJoinQueries);
        result.put("joinFetch: employees loaded", fetchedEmployees);
        result.put("tip", "See the SQL in the console (show-sql is on in the dev profile)");
        return result;
    }
}
