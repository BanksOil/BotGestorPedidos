package com.pedidosagua.backend.order;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<Order, Long> {

    interface DailySalesProjection {
        String getDeliveryDate();
        Long getDeliveredOrders();
        Long getTotalBottles();
        java.math.BigDecimal getTotalAmount();
    }

    interface FlavorPreparationProjection {
        Long getFlavorId();
        String getFlavorName();
        String getColorHex();
        Long getTotalBottles();
        Long getAssignedUserId();
        String getAssignedUserName();
        String getAssignedUserEmail();
        String getAssignedUserRole();
    }

    @EntityGraph(attributePaths = {"items", "assignedUser", "customerProfile"})
    List<Order> findByStatusOrderByCreatedAtDesc(OrderStatus status);

    @EntityGraph(attributePaths = {"items", "assignedUser", "customerProfile"})
    List<Order> findByStatusAndAssignedUser_EmailIgnoreCaseOrderByCreatedAtDesc(OrderStatus status, String email);

    @Query(
            value = """
                    SELECT DATE_FORMAT(o.delivered_at, '%Y-%m-%d') AS deliveryDate,
                           COUNT(*) AS deliveredOrders,
                           COALESCE(SUM(o.total_bottles), 0) AS totalBottles,
                           COALESCE(SUM(order_totals.total_amount), 0) AS totalAmount
                    FROM orders o
                    LEFT JOIN (
                        SELECT order_id, SUM(quantity * unit_price_snapshot) AS total_amount
                        FROM order_items
                        GROUP BY order_id
                    ) order_totals ON order_totals.order_id = o.id
                    WHERE o.status = 'DELIVERED' AND o.delivered_at IS NOT NULL
                    GROUP BY DATE(o.delivered_at)
                    ORDER BY DATE(o.delivered_at) DESC
                    """,
            nativeQuery = true
    )
    List<DailySalesProjection> findDailyDeliveredSalesSummary();

    @Query(
            value = """
                    SELECT oi.flavor_id AS flavorId,
                           COALESCE(f.name, oi.flavor_name_snapshot) AS flavorName,
                           f.color_hex AS colorHex,
                           COALESCE(SUM(oi.quantity), 0) AS totalBottles,
                           u.id AS assignedUserId,
                           u.name AS assignedUserName,
                           u.email AS assignedUserEmail,
                           u.role AS assignedUserRole
                    FROM orders o
                    INNER JOIN order_items oi ON oi.order_id = o.id
                    LEFT JOIN flavors f ON f.id = oi.flavor_id
                    LEFT JOIN flavor_preparation_assignments fpa ON fpa.flavor_id = oi.flavor_id
                    LEFT JOIN users u ON u.id = fpa.user_id
                    WHERE o.status = 'NEW'
                    GROUP BY oi.flavor_id,
                             COALESCE(f.name, oi.flavor_name_snapshot),
                             f.color_hex,
                             u.id,
                             u.name,
                             u.email,
                             u.role
                    ORDER BY totalBottles DESC, flavorName ASC
                    """,
            nativeQuery = true
    )
    List<FlavorPreparationProjection> findNewOrderFlavorPreparationSummary();

    @Query(
            value = """
                    SELECT oi.flavor_id AS flavorId,
                           COALESCE(f.name, oi.flavor_name_snapshot) AS flavorName,
                           f.color_hex AS colorHex,
                           COALESCE(SUM(oi.quantity), 0) AS totalBottles,
                           u.id AS assignedUserId,
                           u.name AS assignedUserName,
                           u.email AS assignedUserEmail,
                           u.role AS assignedUserRole
                    FROM orders o
                    INNER JOIN order_items oi ON oi.order_id = o.id
                    LEFT JOIN flavors f ON f.id = oi.flavor_id
                    INNER JOIN flavor_preparation_assignments fpa ON fpa.flavor_id = oi.flavor_id
                    INNER JOIN users u ON u.id = fpa.user_id
                    WHERE o.status = 'NEW'
                      AND LOWER(u.email) = LOWER(:email)
                    GROUP BY oi.flavor_id,
                             COALESCE(f.name, oi.flavor_name_snapshot),
                             f.color_hex,
                             u.id,
                             u.name,
                             u.email,
                             u.role
                    ORDER BY totalBottles DESC, flavorName ASC
                    """,
            nativeQuery = true
    )
    List<FlavorPreparationProjection> findNewOrderFlavorPreparationSummaryByAssignedUserEmail(@Param("email") String email);

    @Override
    @EntityGraph(attributePaths = {"items", "assignedUser", "customerProfile"})
    java.util.Optional<Order> findById(Long id);
}
