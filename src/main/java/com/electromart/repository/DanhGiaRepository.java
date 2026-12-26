package com.electromart.repository;

import com.electromart.entity.DanhGia;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface DanhGiaRepository extends JpaRepository<DanhGia, Long> {

    @EntityGraph(attributePaths = {"user", "product"})
    List<DanhGia> findByProduct_IdAndVisibleTrueOrderByCreatedAtDesc(Long productId);

    @EntityGraph(attributePaths = {"user", "product"})
    Optional<DanhGia> findByProduct_IdAndUser_Id(Long productId, Long userId);

    @EntityGraph(attributePaths = {"user", "product"})
    List<DanhGia> findAllByOrderByCreatedAtDesc();

    @Query("""
            SELECT d.rating, COUNT(d)
            FROM DanhGia d
            WHERE d.product.id = :productId AND d.visible = true
            GROUP BY d.rating
            """)
    List<Object[]> countVisibleRatingsByProductId(@Param("productId") Long productId);

    @Query("""
            SELECT d.product.id, AVG(d.rating), COUNT(d)
            FROM DanhGia d
            WHERE d.visible = true AND d.product.id IN :productIds
            GROUP BY d.product.id
            """)
    List<Object[]> findVisibleRatingSummariesByProductIds(@Param("productIds") Collection<Long> productIds);
}
