package com.zaobian.order.menu;

public record AdminMenuItem(
        String id,
        String categoryId,
        String name,
        String description,
        int priceFen,
        String emoji,
        String tone,
        String badge,
        boolean active,
        String imageUrl
) {
}
