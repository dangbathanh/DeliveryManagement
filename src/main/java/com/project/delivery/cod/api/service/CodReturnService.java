package com.project.delivery.cod.api.service;

import com.project.delivery.cod.api.dto.request.CompleteCodReturnCommand;
import com.project.delivery.cod.api.dto.request.StartCodReturnCommand;
import com.project.delivery.cod.api.dto.response.CodReturnSnapshot;

public interface CodReturnService {

    // Caller đã khóa Order → Assignment và kiểm tra ownership/lifecycle.
    CodReturnSnapshot startReturn(StartCodReturnCommand command);

    // Caller cập nhật Order/Assignment/proof cùng transaction.
    CodReturnSnapshot completeReturn(CompleteCodReturnCommand command);

    // Đọc state dưới lock cho command/replay, không phải REST read endpoint.
    CodReturnSnapshot requireReturnState(Long orderId, Long assignmentId, Long shipperId);

    CodReturnSnapshot getForAssignment(
            Long orderId,
            Long assignmentId,
            Long shipperId
    );

}
