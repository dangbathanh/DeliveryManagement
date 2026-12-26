package com.project.delivery.realtime.internal.model;

import com.project.delivery.realtime.api.dto.response.RealtimeUpdateResponse;

public record RealtimeUserBroadcast(
        RealtimeRecipientKey recipient,
        RealtimeUpdateResponse message
) {
}
