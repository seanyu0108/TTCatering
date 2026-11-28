package com.zaobian.order.menu;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateMenuItemRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Size(max = 240) String description,
        @Min(0) @Max(10_000_000) int priceFen,
        boolean active
) {
}
