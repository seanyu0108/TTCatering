package com.zaobian.order.menu;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class MenuRepository {

    private final JdbcClient jdbcClient;

    public MenuRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public List<MenuCategory> findAll() {
        Map<String, List<MenuItem>> itemsByCategory = jdbcClient.sql("""
                        select id, category_id, name, description, price_fen, emoji, tone, badge, image_url
                        from menu_items
                        where active = true
                        order by sort_order, id
                        """)
                .query((rs, rowNum) -> new CategoryItem(
                        rs.getString("category_id"),
                        new MenuItem(
                                rs.getString("id"),
                                rs.getString("name"),
                                rs.getString("description"),
                                rs.getInt("price_fen"),
                                rs.getString("emoji"),
                                rs.getString("tone"),
                                rs.getString("badge"),
                                rs.getString("image_url")
                        )))
                .list()
                .stream()
                .collect(Collectors.groupingBy(
                        CategoryItem::categoryId,
                        Collectors.mapping(CategoryItem::item, Collectors.toList())
                ));

        return jdbcClient.sql("""
                        select id, name, eyebrow, description
                        from menu_categories
                        where active = true
                        order by sort_order, id
                        """)
                .query((rs, rowNum) -> new MenuCategory(
                        rs.getString("id"),
                        rs.getString("name"),
                        rs.getString("eyebrow"),
                        rs.getString("description"),
                        itemsByCategory.getOrDefault(rs.getString("id"), List.of())
                ))
                .list();
    }

    public List<AdminMenuCategory> findAllAdmin() {
        Map<String, List<AdminMenuItem>> itemsByCategory =
                jdbcClient.sql("""
                                select id, category_id, name, description, price_fen,
                                       emoji, tone, badge, active, image_url
                                from menu_items
                                order by sort_order, id
                                """)
                        .query((rs, rowNum) -> new CategoryAdminItem(
                                rs.getString("category_id"),
                                new AdminMenuItem(
                                        rs.getString("id"),
                                        rs.getString("category_id"),
                                        rs.getString("name"),
                                        rs.getString("description"),
                                        rs.getInt("price_fen"),
                                        rs.getString("emoji"),
                                        rs.getString("tone"),
                                        rs.getString("badge"),
                                        rs.getBoolean("active"),
                                        rs.getString("image_url")
                                )))
                        .list()
                        .stream()
                        .collect(Collectors.groupingBy(
                                CategoryAdminItem::categoryId,
                                Collectors.mapping(
                                        CategoryAdminItem::item,
                                        Collectors.toList()
                                )
                        ));

        return jdbcClient.sql("""
                        select id, name, eyebrow, description
                        from menu_categories
                        order by sort_order, id
                        """)
                .query((rs, rowNum) -> new AdminMenuCategory(
                        rs.getString("id"),
                        rs.getString("name"),
                        rs.getString("eyebrow"),
                        rs.getString("description"),
                        itemsByCategory.getOrDefault(rs.getString("id"), List.of())
                ))
                .list();
    }

    public void updateItem(
            String id,
            String name,
            String description,
            int priceFen,
            boolean active
    ) {
        int updated = jdbcClient.sql("""
                        update menu_items
                        set name = :name,
                            description = :description,
                            price_fen = :priceFen,
                            active = :active
                        where id = :id
                        """)
                .param("id", id)
                .param("name", name)
                .param("description", description)
                .param("priceFen", priceFen)
                .param("active", active)
                .update();
        if (updated == 0) {
            throw new IllegalArgumentException("Menu item not found: " + id);
        }
    }

    public String findImageUrl(String id) {
        return jdbcClient.sql("select image_url from menu_items where id = :id")
                .param("id", id)
                .query(String.class)
                .optional()
                .orElseThrow(() -> new IllegalArgumentException("Menu item not found: " + id));
    }

    public void updateImageUrl(String id, String imageUrl) {
        int updated = jdbcClient.sql("""
                        update menu_items
                        set image_url = :imageUrl
                        where id = :id
                        """)
                .param("id", id)
                .param("imageUrl", imageUrl)
                .update();
        if (updated == 0) {
            throw new IllegalArgumentException("Menu item not found: " + id);
        }
    }

    private record CategoryItem(String categoryId, MenuItem item) {
    }

    private record CategoryAdminItem(String categoryId, AdminMenuItem item) {
    }
}

