package com.electromart.repository;

import com.electromart.entity.DanhMuc;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface DanhMucRepository extends JpaRepository<DanhMuc, Long> {
    Optional<DanhMuc> findByTenDanhMuc(String tenDanhMuc);
}
