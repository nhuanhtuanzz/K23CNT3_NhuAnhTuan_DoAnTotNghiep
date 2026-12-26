package com.electromart.repository;

import com.electromart.entity.PhuongThucThanhToan;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PhuongThucThanhToanRepository extends JpaRepository<PhuongThucThanhToan, Long> {
    Optional<PhuongThucThanhToan> findByMaPhuongThucAndTrangThaiTrue(String maPhuongThuc);
    Optional<PhuongThucThanhToan> findByMaPhuongThuc(String maPhuongThuc);
}
