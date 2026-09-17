package com.project.order_and_delivery_management.assignment.internal.service;

import com.project.order_and_delivery_management.assignment.internal.model.LockedAssignmentDelivery;
import com.project.order_and_delivery_management.assignment.internal.model.StagedDeliveryProofImage;
import com.project.order_and_delivery_management.core.constant.DeliveryProofType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.function.Predicate;

@Service
public class DeliveryProofOperationService {

    private final DeliveryProofService proofService;
    private final AssignmentDeliveryStateService stateService;
    private final TransactionTemplate transactionTemplate;

    public DeliveryProofOperationService(
            DeliveryProofService proofService,
            AssignmentDeliveryStateService stateService,
            PlatformTransactionManager transactionManager
    ) {
        this.proofService = proofService;
        this.stateService = stateService;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    @Transactional(propagation = Propagation.NEVER)
    public <T> T execute(
            Long orderId,
            Long assignmentId,
            Long shipperId,
            DeliveryProofType proofType,
            List<MultipartFile> files,
            Function<List<StagedDeliveryProofImage>, T> command,
            Predicate<T> newlyRecorded
    ) {
        // Short preflight transaction; all locks are released before storage calls.
        transactionTemplate.executeWithoutResult(status -> {
            LockedAssignmentDelivery state =
                    stateService.lock(orderId, assignmentId, shipperId);
            stateService.requireProofAllowed(state.order(), proofType);
        });

        List<StagedDeliveryProofImage> images =
                proofService.stage(assignmentId, proofType, files);

        proofService.promote(images);

        AtomicBoolean enteredTransaction = new AtomicBoolean(false);
        AtomicInteger completion =
                new AtomicInteger(TransactionSynchronization.STATUS_UNKNOWN);

        T result;
        try {
            result = transactionTemplate.execute(status -> {
                enteredTransaction.set(true);

                TransactionSynchronizationManager.registerSynchronization(
                        new TransactionSynchronization() {
                            @Override
                            public void afterCompletion(int completionStatus) {
                                completion.set(completionStatus);
                            }
                        });

                // Called services re-lock and revalidate the business state.
                return Objects.requireNonNull(
                        command.apply(images), "Proof command returned no result");
            });
        } finally {
            boolean definitelyUnattached = !enteredTransaction.get()
                    || completion.get() == TransactionSynchronization.STATUS_ROLLED_BACK;

            if (definitelyUnattached) {
                proofService.cleanup(images);
            }
        }

        if (!newlyRecorded.test(result)) {
            proofService.cleanup(images);
        }

        return result;
    }
}