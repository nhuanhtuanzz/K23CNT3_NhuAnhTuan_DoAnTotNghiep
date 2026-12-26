
package com.electromart.repository;

import com.electromart.entity.SanPham;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Lock;

import java.util.List;
import jakarta.persistence.LockModeType;

@Repository
public interface SanPhamRepository extends JpaRepository<SanPham, Long> {

    @EntityGraph(attributePaths = "danhMuc")
    @Query("""
        SELECT sp FROM SanPham sp
        WHERE sp.isActive = true
          AND (:keyword IS NULL OR
               LOWER(sp.tenSanPham) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
               LOWER(COALESCE(sp.thuongHieu, '')) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
               LOWER(COALESCE(sp.moTa, '')) LIKE LOWER(CONCAT('%', :keyword, '%')))
          AND (:categoryId IS NULL OR sp.danhMuc.id = :categoryId)
          AND (:brand IS NULL OR LOWER(COALESCE(sp.thuongHieu, '')) = LOWER(:brand))
          AND (:minPrice IS NULL OR sp.gia >= :minPrice)
          AND (:maxPrice IS NULL OR sp.gia <= :maxPrice)
          AND (:inStock = false OR sp.soLuongKho > 0)
        """)
    Page<SanPham> findCatalog(
            @Param("keyword") String keyword,
            @Param("categoryId") Long categoryId,
            @Param("brand") String brand,
            @Param("minPrice") java.math.BigDecimal minPrice,
            @Param("maxPrice") java.math.BigDecimal maxPrice,
            @Param("inStock") boolean inStock,
            Pageable pageable
    );

    @Query("""
        SELECT DISTINCT sp.thuongHieu FROM SanPham sp
        WHERE sp.isActive = true AND sp.thuongHieu IS NOT NULL
          AND TRIM(sp.thuongHieu) <> ''
        ORDER BY sp.thuongHieu
        """)
    List<String> findDistinctActiveBrands();

    @EntityGraph(attributePaths = "danhMuc")
    java.util.Optional<SanPham> findByIdAndIsActiveTrue(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT sp FROM SanPham sp WHERE sp.id = :id AND sp.isActive = true")
    java.util.Optional<SanPham> findActiveByIdForUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT sp FROM SanPham sp WHERE sp.id = :id")
    java.util.Optional<SanPham> findByIdForUpdate(@Param("id") Long id);

    @EntityGraph(attributePaths = "danhMuc")
    @Query("""
        SELECT sp FROM SanPham sp
        WHERE sp.isActive = true AND sp.id <> :productId
          AND (:categoryId IS NULL OR sp.danhMuc.id = :categoryId)
        ORDER BY sp.createdAt DESC, sp.id DESC
        """)
    List<SanPham> findRelatedProducts(
            @Param("productId") Long productId,
            @Param("categoryId") Long categoryId,
            Pageable pageable
    );

    // Lấy danh sách sản phẩm đang kinh doanh theo tên danh mục
    @EntityGraph(attributePaths = "danhMuc")
    @Query("""
            SELECT sp
            FROM SanPham sp
            WHERE LOWER(sp.danhMuc.tenDanhMuc)
                  LIKE LOWER(CONCAT('%', :tenDanhMuc, '%'))
              AND sp.isActive = true
            ORDER BY sp.tenSanPham
            """)
    List<SanPham> findActiveByCategoryName(
            @Param("tenDanhMuc") String tenDanhMuc
    );
    // Lấy sản phẩm đang kinh doanh theo danh mục và thương hiệu
    @EntityGraph(attributePaths = "danhMuc")
    @Query("""
        SELECT sp
        FROM SanPham sp
        WHERE (:tenDanhMuc IS NULL
               OR LOWER(sp.danhMuc.tenDanhMuc)
                  LIKE LOWER(CONCAT('%', :tenDanhMuc, '%')))
          AND (:thuongHieu IS NULL
               OR LOWER(TRIM(sp.thuongHieu)) = LOWER(TRIM(:thuongHieu)))
          AND sp.isActive = true
        ORDER BY sp.tenSanPham
        """)
    List<SanPham> findActiveByCategoryAndBrand(
            @Param("tenDanhMuc") String tenDanhMuc,
            @Param("thuongHieu") String thuongHieu
    );
    // Lấy sản phẩm đang kinh doanh, còn hàng và nằm trong ngân sách
    @EntityGraph(attributePaths = "danhMuc")
    @Query("""
        SELECT sp
        FROM SanPham sp
        WHERE sp.isActive = true
          AND sp.soLuongKho > 0
          AND sp.gia <= :nganSach
          AND (:tenDanhMuc IS NULL
               OR LOWER(sp.danhMuc.tenDanhMuc)
                  LIKE LOWER(CONCAT('%', :tenDanhMuc, '%')))
          AND (:thuongHieu IS NULL
               OR LOWER(TRIM(sp.thuongHieu)) = LOWER(TRIM(:thuongHieu)))
        ORDER BY sp.gia DESC
        """)
    List<SanPham> findActiveProductsWithinBudget(
            @Param("nganSach") java.math.BigDecimal nganSach,
            @Param("tenDanhMuc") String tenDanhMuc,
            @Param("thuongHieu") String thuongHieu
    );
    // Lấy danh sách thương hiệu không trùng nhau theo danh mục
    @Query("""
            SELECT DISTINCT sp.thuongHieu
            FROM SanPham sp
            WHERE LOWER(sp.danhMuc.tenDanhMuc)
                  LIKE LOWER(CONCAT('%', :tenDanhMuc, '%'))
              AND sp.isActive = true
              AND sp.thuongHieu IS NOT NULL
              AND TRIM(sp.thuongHieu) <> ''
            ORDER BY sp.thuongHieu
            """)

    List<String> findDistinctActiveBrandsByCategoryName(
            @Param("tenDanhMuc") String tenDanhMuc
    );

    @Query("""
            SELECT DISTINCT sp.thuongHieu
            FROM SanPham sp
            WHERE sp.danhMuc.id = :categoryId
              AND sp.isActive = true
              AND sp.thuongHieu IS NOT NULL
              AND TRIM(sp.thuongHieu) <> ''
            ORDER BY sp.thuongHieu
            """)
    List<String> findDistinctActiveBrandsByCategoryId(@Param("categoryId") Long categoryId);
}
