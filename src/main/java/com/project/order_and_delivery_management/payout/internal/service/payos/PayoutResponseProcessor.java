package com.project.order_and_delivery_management.payout.internal.service.payos;

import com.project.order_and_delivery_management.core.exception.PayoutProviderException;
import com.project.order_and_delivery_management.core.util.TextNormalizer;
import com.project.order_and_delivery_management.payout.internal.dto.request.PayosCreatePayoutRequest;
import com.project.order_and_delivery_management.payout.internal.dto.response.PayosPayoutApiResponse;
import com.project.order_and_delivery_management.payout.internal.dto.response.PayosPayoutData;
import com.project.order_and_delivery_management.payout.internal.dto.response.PayosPayoutListData;
import com.project.order_and_delivery_management.payout.internal.dto.response.PayosPayoutTransactionData;
import com.project.order_and_delivery_management.payout.internal.model.PayosPayoutResult;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
@ConditionalOnExpression(
        "'${payout.enabled:false}' == 'true'"
                + " or ("
                + "'${refund.enabled:false}' == 'true'"
                + " and "
                + "'${refund.provider:MOCK}'"
                + " == 'PAYOS_PAYOUT'"
                + ")"
)
public class PayoutResponseProcessor {

    private static final String SUCCESS_CODE = "00";
    private static final int PROVIDER_ID_MAX_LENGTH = 100;
    private static final int PROVIDER_STATE_MAX_LENGTH = 50;
    private static final int ACCOUNT_NAME_MAX_LENGTH = 255;

    /*
     * Xử lý response của POST /v1/payouts.
     * Mã nghiệp vụ khác 00 là từ chối tạo payout rõ ràng.
     */
    public PayosPayoutResult process(
            PayosCreatePayoutRequest request,
            PayosPayoutApiResponse<PayosPayoutData> response
    ) {
        requireSuccessfulResponse(response, false);

        return processPayout(
                request,
                response.data()
        );
    }

    /*
     * Xử lý response của GET /v1/payouts/{payoutId}.
     * Lỗi truy vấn không chứng minh payout đã thất bại.
     */
    public PayosPayoutResult processLookup(
            PayosCreatePayoutRequest expectedRequest,
            PayosPayoutApiResponse<PayosPayoutData> response
    ) {
        requireSuccessfulResponse(response, true);

        return processPayout(
                expectedRequest,
                response.data()
        );
    }

    /*
     * Tìm theo referenceId:
     * - 0 kết quả: chưa quan sát thấy payout.
     * - 1 kết quả: kiểm tra toàn bộ dữ liệu.
     * - >1 kết quả: dữ liệu provider mâu thuẫn.
     */
    public Optional<PayosPayoutResult> processSearch(
            PayosCreatePayoutRequest expectedRequest,
            PayosPayoutApiResponse<PayosPayoutListData> response
    ) {
        requireSuccessfulResponse(response, true);

        PayosPayoutListData data = response.data();

        if (data == null || data.payouts() == null) {
            throw inconsistentResponse();
        }

        List<PayosPayoutData> payouts = data.payouts();

        if (payouts.isEmpty()) {
            return Optional.empty();
        }

        if (payouts.size() != 1 || payouts.getFirst() == null) {
            throw inconsistentResponse();
        }

        return Optional.of(
                processPayout(
                        expectedRequest,
                        payouts.getFirst()
                )
        );
    }

    private PayosPayoutResult processPayout(
            PayosCreatePayoutRequest request,
            PayosPayoutData payout
    ) {
        if (request == null || payout == null) {
            throw inconsistentResponse();
        }

        PayosPayoutTransactionData transaction =
                requireSingleTransaction(
                        payout.transactions()
                );

        String payoutId = normalizeRequired(
                payout.id(),
                PROVIDER_ID_MAX_LENGTH
        );

        String transactionId = normalizeRequired(
                transaction.id(),
                PROVIDER_ID_MAX_LENGTH
        );

        String payoutReference = normalizeRequired(
                payout.referenceId(),
                PROVIDER_ID_MAX_LENGTH
        );

        String transactionReference = normalizeRequired(
                transaction.referenceId(),
                PROVIDER_ID_MAX_LENGTH
        );

        String approvalState = normalizeRequired(
                payout.approvalState(),
                PROVIDER_STATE_MAX_LENGTH
        );

        String transactionState = normalizeRequired(
                transaction.state(),
                PROVIDER_STATE_MAX_LENGTH
        );

        String accountName = normalizeOptional(
                transaction.toAccountName(),
                ACCOUNT_NAME_MAX_LENGTH
        );

        /*
         * Không chỉ tin referenceId. Kiểm tra cả số tiền và tài khoản
         * để tránh gắn nhầm kết quả provider vào Withdrawal.
         */
        boolean matches =
                Objects.equals(
                        request.getReferenceId(),
                        payoutReference
                )
                        && Objects.equals(
                        request.getReferenceId(),
                        transactionReference
                )
                        && Objects.equals(
                        request.getAmount(),
                        transaction.amount()
                )
                        && Objects.equals(
                        request.getDescription(),
                        transaction.description()
                )
                        && Objects.equals(
                        request.getToBin(),
                        transaction.toBin()
                )
                        && Objects.equals(
                        request.getToAccountNumber(),
                        transaction.toAccountNumber()
                )
                        && payout.createdAt() != null;

        if (!matches) {
            throw inconsistentResponse();
        }

        return new PayosPayoutResult(
                payoutId,
                transactionId,
                payoutReference,
                approvalState,
                transactionState,
                accountName,
                payout.createdAt()
        );
    }

    private void requireSuccessfulResponse(
            PayosPayoutApiResponse<?> response,
            boolean lookupOperation
    ) {
        if (response == null) {
            throw inconsistentResponse();
        }

        if (!SUCCESS_CODE.equals(response.code())) {
            throw new PayoutProviderException(
                    lookupOperation
                            ? "payOS payout lookup failed with code="
                            + response.code()
                            : "payOS rejected payout creation with code="
                            + response.code(),
                    lookupOperation
            );
        }

        if (response.data() == null) {
            throw inconsistentResponse();
        }
    }

    private PayosPayoutTransactionData
    requireSingleTransaction(
            List<PayosPayoutTransactionData> transactions
    ) {
        if (transactions == null
                || transactions.size() != 1
                || transactions.getFirst() == null) {
            throw inconsistentResponse();
        }

        return transactions.getFirst();
    }

    private String normalizeRequired(
            String value,
            int maxLength
    ) {
        String normalized = TextNormalizer.trimToNull(value);

        if (normalized == null
                || normalized.length() > maxLength) {
            throw inconsistentResponse();
        }

        return normalized;
    }

    private String normalizeOptional(
            String value,
            int maxLength
    ) {
        String normalized = TextNormalizer.trimToNull(value);

        if (normalized != null
                && normalized.length() > maxLength) {
            throw inconsistentResponse();
        }

        return normalized;
    }

    private PayoutProviderException inconsistentResponse() {
        return new PayoutProviderException(
                "payOS returned an inconsistent payout response",
                true
        );
    }
}