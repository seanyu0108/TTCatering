package com.zaobian.order.menu;

import java.util.List;

public record AdminMenuCategory(
        String id,
        String name,
        String eyebrow,
        String description,
        List<AdminMenuItem> items
) {
}
