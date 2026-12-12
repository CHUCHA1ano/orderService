package com.innowise.orderservice.model.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;
import org.hibernate.annotations.UuidGenerator;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "orders")
@SQLRestriction("deleted = false")
@SQLDelete(sql = "UPDATE orders SET deleted = true, version = version + 1 WHERE id = ? AND version = ?")
public class Order extends BaseEntity {

    @Id
    @UuidGenerator
    private UUID id;

    /**
     * Reference to the user in userService. Intentionally no FK: the user
     * lives in a different database owned by another microservice.
     */
    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrderStatus status = OrderStatus.NEW;

    @Column(name = "total_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalPrice;

    @Builder.Default
    @Column(nullable = false)
    private Boolean deleted = false;

    /**
     * Optimistic locking: two concurrent updates loaded from the same snapshot
     * cannot both commit — the loser gets 409 instead of silently overwriting.
     */
    @Version
    @Column(nullable = false)
    private Long version;

    /**
     * The order is soft-deleted ({@link SQLDelete}), so positions must survive
     * the deletion: a soft-deleted order still references its historical items,
     * and an item referenced by any order (even a deleted one) must stay
     * protected from deletion. PERSIST/MERGE are all that create needs; removed
     * positions are deleted explicitly by the service on update.
     */
    @Builder.Default
    @OneToMany(mappedBy = "order", cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    private List<OrderItem> items = new ArrayList<>();
}
