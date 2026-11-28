package com.zaobian.order.admin;

import java.time.Instant;

public record AdminSession(
        String token,
        String username,
        String displayName,
        Instant expiresAt
) {
}
