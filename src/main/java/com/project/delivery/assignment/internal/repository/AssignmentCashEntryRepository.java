package com.project.delivery.assignment.internal.repository;

import com.project.delivery.assignment.internal.entity.AssignmentCashEntry;
import com.project.delivery.core.constant.AssignmentCashEntryType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface AssignmentCashEntryRepository
        extends JpaRepository<AssignmentCashEntry, Long> {

    Optional<AssignmentCashEntry> findByAssignmentIdAndEntryType(
            Long assignmentId,
            AssignmentCashEntryType entryType
    );

    List<AssignmentCashEntry> findByAssignmentIdInOrderByRecordedAtAscIdAsc(
            Collection<Long> assignmentIds
    );
}
