package com.innowise.orderservice.repository;

import com.innowise.orderservice.model.entity.Item;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface ItemRepository extends JpaRepository<Item, UUID> {

    /**
     * Guards item deletion: the order_items FK is RESTRICT, so a referenced item
     * must produce a readable 409 instead of a low-level constraint violation.
     * <p>
     * Native SQL is used on purpose and there is no {@code deleted = false}
     * filter: a position of a soft-deleted order still references the item, and
     * deleting the item would break the historical order. Any reference blocks
     * the deletion.
     */
    @Query(value = "select exists (select 1 from order_items where item_id = :itemId)",
            nativeQuery = true)
    boolean existsOrderItemByItemId(@Param("itemId") UUID itemId);
}
