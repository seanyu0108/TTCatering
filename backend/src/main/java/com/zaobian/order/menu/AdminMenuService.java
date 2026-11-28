package com.zaobian.order.menu;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.zaobian.order.common.ApiException;

@Service
public class AdminMenuService {

    private final MenuRepository menuRepository;

    public AdminMenuService(MenuRepository menuRepository) {
        this.menuRepository = menuRepository;
    }

    public List<AdminMenuCategory> getMenu() {
        return menuRepository.findAllAdmin();
    }

    public AdminMenuItem updateItem(String id, UpdateMenuItemRequest request) {
        menuRepository.updateItem(
                id,
                request.name().trim(),
                request.description().trim(),
                request.priceFen(),
                request.active()
        );
        return getMenu().stream()
                .flatMap(category -> category.items().stream())
                .filter(item -> item.id().equals(id))
                .findFirst()
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "MENU_ITEM_NOT_FOUND",
                        "菜品不存在"
                ));
    }

    public String getImageUrl(String id) {
        return menuRepository.findImageUrl(id);
    }

    public String updateImageUrl(String id, String imageUrl) {
        menuRepository.updateImageUrl(id, imageUrl);
        return imageUrl;
    }
}
