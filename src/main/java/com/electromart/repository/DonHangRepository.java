package com.electromart.repository;

import com.electromart.entity.DonHang;
import com.electromart.entity.OrderStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DonHangRepository extends JpaRepository<DonHang, Long> {
    long countByStatus(OrderStatus status);

    @EntityGraph(attributePaths = "user")
    List<DonHang> findAllByOrderByOrderDateDesc();

    @EntityGraph(attributePaths = "user")
    List<DonHang> findByStatusOrderByOrderDateDesc(OrderStatus status);

    @EntityGraph(attributePaths = "user")
    List<DonHang> findByUser_IdOrderByOrderDateDesc(Long userId);

    @EntityGraph(attributePaths = "user")
    Optional<DonHang> findByIdAndUser_Id(Long id, Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM DonHang o WHERE o.id = :id")
    Optional<DonHang> findByIdForUpdate(@Param("id") Long id);
}
