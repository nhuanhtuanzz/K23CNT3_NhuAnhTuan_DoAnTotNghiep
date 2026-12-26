package com.electromart.repository;

import com.electromart.entity.CartItem;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {

    @EntityGraph(attributePaths = {"product", "product.danhMuc"})
    List<CartItem> findByUser_IdOrderByCreatedAtDesc(Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT item FROM CartItem item WHERE item.user.id = :userId ORDER BY item.id ASC")
    List<CartItem> lockForCheckout(@Param("userId") Long userId);

    Optional<CartItem> findByUser_IdAndProduct_Id(Long userId, Long productId);

    Optional<CartItem> findByIdAndUser_Id(Long id, Long userId);

    void deleteByUser_Id(Long userId);
}
