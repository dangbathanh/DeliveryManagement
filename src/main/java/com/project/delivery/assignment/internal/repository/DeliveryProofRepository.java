package com.project.delivery.assignment.internal.repository;

import com.project.delivery.core.constant.DeliveryProofType;
import com.project.delivery.assignment.internal.entity.DeliveryProof;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DeliveryProofRepository
        extends JpaRepository<DeliveryProof, Long> {

    boolean existsByAssignmentIdAndProofType(
            Long assignmentId,
            DeliveryProofType proofType
    );

    List<DeliveryProof>
    findByAssignmentIdAndProofTypeOrderBySequenceAsc(
            Long assignmentId,
            DeliveryProofType proofType
    );

    List<DeliveryProof>
    findByAssignmentIdOrderByRecordedAtAscSequenceAsc(
            Long assignmentId
    );

}