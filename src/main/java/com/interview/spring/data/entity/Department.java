package com.interview.spring.data.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.List;

/**
 * TOPIC: bidirectional One-to-Many.
 *
 * <p>{@code mappedBy = "department"} means Employee.department is the OWNING side (it has the foreign key
 * column). The collection is LAZY by default for @OneToMany - accessing it outside a transaction throws
 * LazyInitializationException (open-in-view is disabled in application.yml on purpose).
 */
@Entity
@Table(name = "departments")
public class Department extends BaseEntity {

    @Column(nullable = false, unique = true, length = 60)
    private String name;

    private String location;

    @OneToMany(mappedBy = "department")
    private List<Employee> employees = new ArrayList<>();

    protected Department() {
        // required by JPA
    }

    public Department(String name, String location) {
        this.name = name;
        this.location = location;
    }

    /** Helper keeps both sides of the bidirectional relation in sync. */
    public void addEmployee(Employee employee) {
        employees.add(employee);
        employee.setDepartment(this);
    }

    public String getName() {
        return name;
    }

    public String getLocation() {
        return location;
    }

    public List<Employee> getEmployees() {
        return employees;
    }
}
