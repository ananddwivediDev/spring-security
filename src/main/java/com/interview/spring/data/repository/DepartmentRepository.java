package com.interview.spring.data.repository;

import com.interview.spring.data.entity.Department;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface DepartmentRepository extends JpaRepository<Department, Long> {

    Optional<Department> findByNameIgnoreCase(String name);

    /** JOIN FETCH loads departments AND their employees in ONE query (fix for N+1). */
    @Query("select distinct d from Department d left join fetch d.employees")
    List<Department> findAllWithEmployees();
}
