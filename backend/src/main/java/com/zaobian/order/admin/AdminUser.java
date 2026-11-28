package com.zaobian.order.admin;

record AdminUser(
        String username,
        String passwordHash,
        String displayName,
        boolean active
) {
}
