package com.project.delivery.commission.internal.repository;

import com.project.delivery.commission.internal.entity.AssignmentCommission;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AssignmentCommissionRepository
        extends JpaRepository<AssignmentCommission, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT commission
            FROM AssignmentCommission commission
            WHERE commission.assignmentId = :assignmentId
            """)
    Optional<AssignmentCommission> findByAssignmentIdForUpdate(
            @Param("assignmentId") Long assignmentId
    );
}