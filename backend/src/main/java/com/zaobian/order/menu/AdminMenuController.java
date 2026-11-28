package com.zaobian.order.menu;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.zaobian.order.image.ImageStorageService;

@RestController
@RequestMapping("/api/v1/admin/menu")
public class AdminMenuController {

    private final AdminMenuService adminMenuService;
    private final ImageStorageService imageStorageService;

    public AdminMenuController(
            AdminMenuService adminMenuService,
            ImageStorageService imageStorageService
    ) {
        this.adminMenuService = adminMenuService;
        this.imageStorageService = imageStorageService;
    }

    @GetMapping
    public List<AdminMenuCategory> getMenu() {
        return adminMenuService.getMenu();
    }

    @PatchMapping("/items/{id}")
    public AdminMenuItem updateItem(
            @PathVariable String id,
            @Valid @RequestBody UpdateMenuItemRequest request
    ) {
        return adminMenuService.updateItem(id, request);
    }

    @PostMapping("/items/{id}/image")
    public ImageUpdateResponse uploadImage(
            @PathVariable String id,
            @RequestParam("file") MultipartFile file
    ) {
        String oldImageUrl = adminMenuService.getImageUrl(id);
        String imageUrl = imageStorageService.storeMenuImage(file);
        adminMenuService.updateImageUrl(id, imageUrl);
        imageStorageService.deleteIfManaged(oldImageUrl);
        return new ImageUpdateResponse(imageUrl);
    }

    @DeleteMapping("/items/{id}/image")
    public ImageUpdateResponse resetImage(@PathVariable String id) {
        String oldImageUrl = adminMenuService.getImageUrl(id);
        String defaultImageUrl = "/static/menu/" + id + ".jpg";
        adminMenuService.updateImageUrl(id, defaultImageUrl);
        imageStorageService.deleteIfManaged(oldImageUrl);
        return new ImageUpdateResponse(defaultImageUrl);
    }

    public record ImageUpdateResponse(String imageUrl) {
    }
}
