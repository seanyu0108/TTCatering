package com.zaobian.order.coupon;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class CouponRepository {

    private final JdbcClient jdbcClient;

    public CouponRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public java.util.List<CouponView> findAvailable(String customerKey) {
        return jdbcClient.sql("""
                        select c.id, c.title, c.description, c.discount_type,
                               c.discount_value, c.max_discount_fen, c.minimum_fen,
                               c.total_quantity, c.starts_at, c.ends_at, c.active,
                               (select count(*) from coupon_claims x where x.coupon_id = c.id)
                                   as claimed_count,
                               cc.id as claim_id, cc.used_at
                        from coupons c
                        left join coupon_claims cc
                               on cc.coupon_id = c.id and cc.customer_key = :customerKey
                        where c.active = true
                          and now() between c.starts_at and c.ends_at
                          and (
                              c.total_quantity is null
                              or (select count(*) from coupon_claims x where x.coupon_id = c.id)
                                  < c.total_quantity
                              or cc.id is not null
                          )
                        order by c.created_at desc
                        """)
                .param("customerKey", customerKey)
                .query(this::mapView)
                .list();
    }

    public java.util.List<CouponView> findAllAdmin() {
        return jdbcClient.sql("""
                        select c.id, c.title, c.description, c.discount_type,
                               c.discount_value, c.max_discount_fen, c.minimum_fen,
                               c.total_quantity, c.starts_at, c.ends_at, c.active,
                               (select count(*) from coupon_claims x where x.coupon_id = c.id)
                                   as claimed_count,
                               null::uuid as claim_id, null::timestamptz as used_at
                        from coupons c
                        order by c.created_at desc
                        """)
                .query(this::mapView)
                .list();
    }

    public void insert(
            UUID id,
            CreateCouponRequest request
    ) {
        jdbcClient.sql("""
                        insert into coupons (
                            id, title, description, discount_type, discount_value,
                            max_discount_fen, minimum_fen, total_quantity,
                            starts_at, ends_at, active
                        ) values (
                            :id, :title, :description, :discountType, :discountValue,
                            :maxDiscountFen, :minimumFen, :totalQuantity,
                            :startsAt, :endsAt, :active
                        )
                        """)
                .param("id", id)
                .param("title", request.title().trim())
                .param("description", request.description() == null
                        ? ""
                        : request.description().trim())
                .param("discountType", request.discountType().name())
                .param("discountValue", request.discountValue())
                .param("maxDiscountFen", request.maxDiscountFen())
                .param("minimumFen", request.minimumFen())
                .param("totalQuantity", request.totalQuantity())
                .param("startsAt", java.sql.Timestamp.from(request.startsAt()))
                .param("endsAt", java.sql.Timestamp.from(request.endsAt()))
                .param("active", request.active())
                .update();
    }

    public void setActive(UUID id, boolean active) {
        int updated = jdbcClient.sql("""
                        update coupons set active = :active where id = :id
                        """)
                .param("id", id)
                .param("active", active)
                .update();
        if (updated == 0) {
            throw new IllegalArgumentException("Coupon not found: " + id);
        }
    }

    public Optional<CouponForClaim> findForClaim(boolean lock, UUID couponId) {
        String sql = """
                select id, title, description, discount_type, discount_value,
                       max_discount_fen, minimum_fen, total_quantity,
                       starts_at, ends_at, active
                from coupons
                where id = :id
                """ + (lock ? " for update" : "");
        return jdbcClient.sql(sql)
                .param("id", couponId)
                .query(this::mapForClaim)
                .optional();
    }

    public int countClaims(UUID couponId) {
        return jdbcClient.sql("""
                        select count(*) from coupon_claims where coupon_id = :couponId
                        """)
                .param("couponId", couponId)
                .query(Integer.class)
                .single();
    }

    public Optional<UUID> findClaimId(UUID couponId, String customerKey) {
        return jdbcClient.sql("""
                        select id
                        from coupon_claims
                        where coupon_id = :couponId and customer_key = :customerKey
                        """)
                .param("couponId", couponId)
                .param("customerKey", customerKey)
                .query(UUID.class)
                .optional();
    }

    public void insertClaim(UUID claimId, UUID couponId, String customerKey) {
        jdbcClient.sql("""
                        insert into coupon_claims (id, coupon_id, customer_key)
                        values (:claimId, :couponId, :customerKey)
                        """)
                .param("claimId", claimId)
                .param("couponId", couponId)
                .param("customerKey", customerKey)
                .update();
    }

    public Optional<ClaimedCoupon> findClaimForOrder(
            UUID claimId,
            String customerKey,
            boolean lock
    ) {
        String sql = """
                select cc.id as claim_id, cc.used_at, c.id as coupon_id, c.title,
                       c.discount_type, c.discount_value, c.max_discount_fen,
                       c.minimum_fen, c.starts_at, c.ends_at, c.active
                from coupon_claims cc
                join coupons c on c.id = cc.coupon_id
                where cc.id = :claimId and cc.customer_key = :customerKey
                """ + (lock ? " for update of cc, c" : "");
        return jdbcClient.sql(sql)
                .param("claimId", claimId)
                .param("customerKey", customerKey)
                .query(this::mapClaimed)
                .optional();
    }

    public void markUsed(UUID claimId, UUID orderId, Instant usedAt) {
        jdbcClient.sql("""
                        update coupon_claims
                        set used_at = :usedAt, used_order_id = :orderId
                        where id = :claimId and used_at is null
                        """)
                .param("claimId", claimId)
                .param("orderId", orderId)
                .param("usedAt", java.sql.Timestamp.from(usedAt))
                .update();
    }

    private CouponView mapView(ResultSet rs, int rowNum) throws SQLException {
        Integer totalQuantity = rs.getObject("total_quantity", Integer.class);
        int claimedCount = rs.getInt("claimed_count");
        UUID claimId = rs.getObject("claim_id", UUID.class);
        return new CouponView(
                rs.getObject("id", UUID.class),
                rs.getString("title"),
                rs.getString("description"),
                CouponDiscountType.valueOf(rs.getString("discount_type")),
                rs.getInt("discount_value"),
                rs.getObject("max_discount_fen", Integer.class),
                rs.getInt("minimum_fen"),
                totalQuantity,
                claimedCount,
                totalQuantity == null ? null : Math.max(0, totalQuantity - claimedCount),
                rs.getTimestamp("starts_at").toInstant(),
                rs.getTimestamp("ends_at").toInstant(),
                rs.getBoolean("active"),
                claimId,
                claimId != null,
                rs.getTimestamp("used_at") == null
                        ? null
                        : rs.getTimestamp("used_at").toInstant()
        );
    }

    private CouponForClaim mapForClaim(ResultSet rs, int rowNum) throws SQLException {
        return new CouponForClaim(
                rs.getObject("id", UUID.class),
                rs.getString("title"),
                CouponDiscountType.valueOf(rs.getString("discount_type")),
                rs.getInt("discount_value"),
                rs.getObject("max_discount_fen", Integer.class),
                rs.getInt("minimum_fen"),
                rs.getObject("total_quantity", Integer.class),
                rs.getTimestamp("starts_at").toInstant(),
                rs.getTimestamp("ends_at").toInstant(),
                rs.getBoolean("active")
        );
    }

    private ClaimedCoupon mapClaimed(ResultSet rs, int rowNum) throws SQLException {
        return new ClaimedCoupon(
                rs.getObject("claim_id", UUID.class),
                rs.getObject("coupon_id", UUID.class),
                rs.getString("title"),
                CouponDiscountType.valueOf(rs.getString("discount_type")),
                rs.getInt("discount_value"),
                rs.getObject("max_discount_fen", Integer.class),
                rs.getInt("minimum_fen"),
                rs.getTimestamp("starts_at").toInstant(),
                rs.getTimestamp("ends_at").toInstant(),
                rs.getBoolean("active"),
                rs.getTimestamp("used_at") == null
                        ? null
                        : rs.getTimestamp("used_at").toInstant()
        );
    }

    record CouponForClaim(
            UUID id,
            String title,
            CouponDiscountType discountType,
            int discountValue,
            Integer maxDiscountFen,
            int minimumFen,
            Integer totalQuantity,
            Instant startsAt,
            Instant endsAt,
            boolean active
    ) {
    }
}
