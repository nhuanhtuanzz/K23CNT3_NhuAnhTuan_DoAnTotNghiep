package com.electromart.repository;

import com.electromart.entity.ChiTietDonHang;
import com.electromart.entity.OrderStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ChiTietDonHangRepository extends JpaRepository<ChiTietDonHang, Long> {
    @EntityGraph(attributePaths = {"product"})
    List<ChiTietDonHang> findByOrder_IdOrderByIdAsc(Long orderId);

    boolean existsByOrder_User_IdAndOrder_StatusAndProduct_Id(Long userId, OrderStatus status, Long productId);
}
