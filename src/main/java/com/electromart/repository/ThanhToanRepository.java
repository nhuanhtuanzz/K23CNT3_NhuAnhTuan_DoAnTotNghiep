package com.electromart.repository;

import com.electromart.entity.ThanhToan;
import com.electromart.entity.PaymentStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.math.BigDecimal;

public interface ThanhToanRepository extends JpaRepository<ThanhToan, Long> {
    @Query("SELECT SUM(p.amount) FROM ThanhToan p WHERE p.status = :status")
    BigDecimal sumByStatus(@Param("status") PaymentStatus status);

    @EntityGraph(attributePaths = "phuongThuc")
    Optional<ThanhToan> findFirstByOrder_IdOrderByCreatedAtDesc(Long orderId);

    @EntityGraph(attributePaths = "phuongThuc")
    Optional<ThanhToan> findFirstByOrder_IdOrderByCreatedAtDescIdDesc(Long orderId);

    boolean existsByOrder_IdAndStatus(Long orderId, PaymentStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @EntityGraph(attributePaths = {"order", "order.user", "phuongThuc"})
    @Query("SELECT p FROM ThanhToan p WHERE p.id = :id")
    Optional<ThanhToan> findByIdForUpdate(@Param("id") Long id);
}
