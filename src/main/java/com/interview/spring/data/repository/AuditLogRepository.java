package com.interview.spring.data.repository;

import com.interview.spring.data.entity.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    long countByMessageStartingWith(String prefix);
}
