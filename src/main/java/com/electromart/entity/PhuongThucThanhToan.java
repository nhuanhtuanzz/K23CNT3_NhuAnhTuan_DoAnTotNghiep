package com.electromart.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "phuong_thuc_thanh_toan")
public class PhuongThucThanhToan {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ten_phuong_thuc", nullable = false, length = 100)
    private String tenPhuongThuc;

    @Column(name = "ma_phuong_thuc", nullable = false, length = 50)
    private String maPhuongThuc;

    @Column(name = "mo_ta", length = 255)
    private String moTa;

    @Column(name = "trang_thai", nullable = false)
    private Boolean trangThai;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    public Long getId() { return id; }
    public void setTenPhuongThuc(String tenPhuongThuc) { this.tenPhuongThuc = tenPhuongThuc; }
    public void setMaPhuongThuc(String maPhuongThuc) { this.maPhuongThuc = maPhuongThuc; }
    public void setMoTa(String moTa) { this.moTa = moTa; }
    public void setTrangThai(Boolean trangThai) { this.trangThai = trangThai; }
    public String getTenPhuongThuc() { return tenPhuongThuc; }
    public String getMaPhuongThuc() { return maPhuongThuc; }
    public String getMoTa() { return moTa; }
    public Boolean getTrangThai() { return trangThai; }
}
