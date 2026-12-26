package com.electromart.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Entity representing a product category (danh mục).
 */
@Entity
@Table(name = "danh_muc")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DanhMuc {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ten_danh_muc", nullable = false, length = 100, unique = true)
    private String tenDanhMuc;

    @Column(columnDefinition = "TEXT")
    private String moTa;

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    @Column(name = "created_at", updatable = false, columnDefinition = "TIMESTAMP DEFAULT CURRENT_TIMESTAMP")
    private java.time.LocalDateTime createdAt;

    // bi‑directional relationship – not required for dashboard but convenient
    @OneToMany(mappedBy = "danhMuc", fetch = FetchType.LAZY)
    private java.util.List<SanPham> sanPhams;
}
