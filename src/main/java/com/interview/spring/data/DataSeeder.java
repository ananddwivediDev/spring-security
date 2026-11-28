package com.interview.spring.data;

import com.interview.spring.data.entity.AppUser;
import com.interview.spring.data.entity.Department;
import com.interview.spring.data.entity.Employee;
import com.interview.spring.data.repository.AppUserRepository;
import com.interview.spring.data.repository.DepartmentRepository;
import com.interview.spring.data.repository.EmployeeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * TOPIC: CommandLineRunner / ApplicationRunner - code that runs once after the context has started.
 * Seeds departments, employees and two users (passwords are stored BCrypt-hashed).
 */
@Component
@Order(1)
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final DepartmentRepository departments;
    private final EmployeeRepository employees;
    private final AppUserRepository users;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(DepartmentRepository departments, EmployeeRepository employees, AppUserRepository users,
                      PasswordEncoder passwordEncoder) {
        this.departments = departments;
        this.employees = employees;
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (departments.count() > 0) {
            return;
        }
        Department engineering = new Department("Engineering", "Bengaluru");
        Department hr = new Department("HR", "Pune");
        Department finance = new Department("Finance", "Mumbai");
        Department sales = new Department("Sales", "Delhi");
        departments.saveAll(List.of(engineering, hr, finance, sales));

        add(engineering, "EMP-001", "Asha Rao", "asha@corp.com", "185000", "2016-03-10");
        add(engineering, "EMP-002", "Ravi Kumar", "ravi@corp.com", "125000", "2019-07-01");
        add(engineering, "EMP-003", "Arjun Mehta", "arjun@corp.com", "210000", "2012-05-05");
        add(engineering, "EMP-004", "Neha Singh", "neha@corp.com", "90000", "2023-06-12");
        add(hr, "EMP-005", "Meera Iyer", "meera@corp.com", "70000", "2021-11-20");
        add(hr, "EMP-006", "Sneha Patil", "sneha@corp.com", "65000", "2020-08-25");
        add(finance, "EMP-007", "Vikram Shah", "vikram@corp.com", "160000", "2008-02-28");
        add(finance, "EMP-008", "Rahul Verma", "rahul@corp.com", "98000", "2016-04-18");
        add(sales, "EMP-009", "Kiran Das", "kiran@corp.com", "88000", "2010-01-15");
        add(sales, "EMP-010", "Priya Nair", "priya@corp.com", "102000", "2018-09-09");

        users.save(new AppUser("admin", passwordEncoder.encode("admin123"), "ADMIN,USER"));
        users.save(new AppUser("user", passwordEncoder.encode("user123"), "USER"));

        log.info("Seeded {} departments, {} employees, {} users", departments.count(), employees.count(),
                users.count());
    }

    private void add(Department dept, String code, String name, String email, String salary, String joined) {
        Employee e = new Employee(code, name, email, new BigDecimal(salary), LocalDate.parse(joined));
        dept.addEmployee(e);
        employees.save(e);
    }
}
