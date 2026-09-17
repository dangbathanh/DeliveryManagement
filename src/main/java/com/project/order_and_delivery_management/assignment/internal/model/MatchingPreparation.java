package com.project.order_and_delivery_management.assignment.internal.model;

public record MatchingPreparation(
        MatchingAttemptContext attempt,
        MatchingResult result
) {

    public MatchingPreparation {
        boolean hasAttempt = attempt != null;
        boolean hasResult = result != null;

        if (hasAttempt == hasResult) {
            throw new IllegalArgumentException(
                    "Preparation must contain either attempt or result"
            );
        }
    }

    public static MatchingPreparation ready(
            MatchingAttemptContext attempt
    ) {
        if (attempt == null) {
            throw new IllegalArgumentException(
                    "Matching attempt is required"
            );
        }

        return new MatchingPreparation(attempt, null);
    }

    public static MatchingPreparation completed(
            MatchingResult result
    ) {
        if (result == null) {
            throw new IllegalArgumentException(
                    "Matching result is required"
            );
        }

        return new MatchingPreparation(null, result);
    }

    public boolean isReady() {
        return attempt != null;
    }
}