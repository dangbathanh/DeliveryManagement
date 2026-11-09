package com.project.delivery.rating.api.dto.request;

import com.project.delivery.core.constant.BaseConstant;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateShipperRatingRequest(
        @NotNull
        @Min(BaseConstant.SHIPPER_RATING_MIN_SCORE)
        @Max(BaseConstant.SHIPPER_RATING_MAX_SCORE)
        Integer score,

        @Size(max = BaseConstant.SHIPPER_RATING_COMMENT_MAX_LENGTH)
        String comment
) {
    public CreateShipperRatingRequest {
        comment = comment == null || comment.isBlank()
                ? null
                : comment.strip();
    }
}