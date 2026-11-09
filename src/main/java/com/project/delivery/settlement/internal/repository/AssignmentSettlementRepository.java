package com.project.delivery.settlement.internal.repository;

import com.project.delivery.settlement.internal.entity.AssignmentSettlement;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AssignmentSettlementRepository
        extends JpaRepository<AssignmentSettlement, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT settlement
            FROM AssignmentSettlement settlement
            WHERE settlement.assignmentId = :assignmentId
            """)
    Optional<AssignmentSettlement>
    findByAssignmentIdForUpdate(
            @Param("assignmentId") Long assignmentId
    );
}