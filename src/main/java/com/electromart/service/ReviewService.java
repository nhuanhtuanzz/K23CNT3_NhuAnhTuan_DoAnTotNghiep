package com.electromart.service;

import com.electromart.dto.AdminReviewStats;
import com.electromart.dto.ProductRatingSummary;
import com.electromart.dto.ProductReviewView;
import com.electromart.entity.DanhGia;
import com.electromart.entity.OrderStatus;
import com.electromart.entity.SanPham;
import com.electromart.entity.User;
import com.electromart.repository.ChiTietDonHangRepository;
import com.electromart.repository.DanhGiaRepository;
import com.electromart.repository.SanPhamRepository;
import com.electromart.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@RequiredArgsConstructor
public class ReviewService {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final DanhGiaRepository danhGiaRepository;
    private final SanPhamRepository sanPhamRepository;
    private final UserRepository userRepository;
    private final ChiTietDonHangRepository chiTietDonHangRepository;

    @Transactional(readOnly = true)
    public List<ProductReviewView> getVisibleProductReviews(Long productId) {
        return danhGiaRepository.findByProduct_IdAndVisibleTrueOrderByCreatedAtDesc(productId).stream()
                .map(this::toView)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductRatingSummary getProductRatingSummary(Long productId) {
        Map<Integer, Long> counts = new LinkedHashMap<>();
        for (int star = 5; star >= 1; star--) {
            counts.put(star, 0L);
        }
        long total = 0L;
        long weightedSum = 0L;
        for (Object[] row : danhGiaRepository.countVisibleRatingsByProductId(productId)) {
            int star = ((Number) row[0]).intValue();
            long count = ((Number) row[1]).longValue();
            if (star >= 1 && star <= 5) {
                counts.put(star, count);
                total += count;
                weightedSum += (long) star * count;
            }
        }
        Map<Integer, Integer> percentages = new LinkedHashMap<>();
        for (int star = 5; star >= 1; star--) {
            int pct = total == 0 ? 0 : (int) Math.round((counts.get(star) * 100.0) / total);
            percentages.put(star, pct);
        }
        double average = total == 0 ? 0.0 : Math.round((weightedSum * 10.0) / total) / 10.0;
        return new ProductRatingSummary(average, total, counts, percentages);
    }

    @Transactional(readOnly = true)
    public Map<Long, ProductRatingSummary> getProductRatingMap(Collection<Long> productIds) {
        if (productIds == null || productIds.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<Long, ProductRatingSummary> result = new HashMap<>();
        for (Object[] row : danhGiaRepository.findVisibleRatingSummariesByProductIds(productIds)) {
            Long productId = ((Number) row[0]).longValue();
            double avg = row[1] == null ? 0.0 : Math.round(((Number) row[1]).doubleValue() * 10.0) / 10.0;
            long count = ((Number) row[2]).longValue();
            result.put(productId, new ProductRatingSummary(avg, count, Map.of(), Map.of()));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public Optional<ProductReviewView> getCustomerReviewForProduct(String email, Long productId) {
        if (email == null || email.isBlank()) return Optional.empty();
        User user = userRepository.findByEmail(normalizeEmail(email)).orElse(null);
        if (user == null) return Optional.empty();
        return danhGiaRepository.findByProduct_IdAndUser_Id(productId, user.getId()).map(this::toView);
    }

    @Transactional(readOnly = true)
    public boolean hasVerifiedPurchase(String email, Long productId) {
        if (email == null || email.isBlank()) return false;
        User user = userRepository.findByEmail(normalizeEmail(email)).orElse(null);
        if (user == null) return false;
        return chiTietDonHangRepository.existsByOrder_User_IdAndOrder_StatusAndProduct_Id(
                user.getId(), OrderStatus.COMPLETED, productId);
    }

    @Transactional
    public void submitReview(String email, Long productId, int rating, String comment) {
        if (rating < 1 || rating > 5) {
            throw new IllegalArgumentException("Vui lòng chọn số sao từ 1 đến 5.");
        }
        String normalizedComment = comment == null ? null : comment.trim();
        if (normalizedComment != null && normalizedComment.isEmpty()) {
            normalizedComment = null;
        }
        if (normalizedComment != null && normalizedComment.length() > 1000) {
            throw new IllegalArgumentException("Nội dung đánh giá không được vượt quá 1000 ký tự.");
        }

        User user = findUser(email);
        SanPham product = sanPhamRepository.findByIdAndIsActiveTrue(productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm."));

        boolean verifiedPurchase = chiTietDonHangRepository.existsByOrder_User_IdAndOrder_StatusAndProduct_Id(
                user.getId(), OrderStatus.COMPLETED, product.getId());

        DanhGia review = danhGiaRepository.findByProduct_IdAndUser_Id(product.getId(), user.getId())
                .orElseGet(() -> {
                    DanhGia created = new DanhGia();
                    created.setProduct(product);
                    created.setUser(user);
                    created.setVisible(true);
                    return created;
                });

        review.setRating(rating);
        review.setComment(normalizedComment);
        if (verifiedPurchase) {
            review.setVerifiedPurchase(true);
        }
        danhGiaRepository.save(review);
    }

    @Transactional
    public void deleteCustomerReview(String email, Long productId, Long reviewId) {
        User user = findUser(email);
        DanhGia review = danhGiaRepository.findById(reviewId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đánh giá."));
        if (!review.getUser().getId().equals(user.getId()) || !review.getProduct().getId().equals(productId)) {
            throw new IllegalArgumentException("Bạn không có quyền xóa đánh giá này.");
        }
        danhGiaRepository.delete(review);
    }

    @Transactional(readOnly = true)
    public List<ProductReviewView> getAdminReviews(Integer rating, boolean lowRating, String visibility, String search) {
        String query = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
        Boolean visibilityFilter = parseVisibility(visibility);

        return danhGiaRepository.findAllByOrderByCreatedAtDesc().stream()
                .filter(review -> {
                    int r = review.getRating() == null ? 0 : review.getRating();
                    if (lowRating) return r >= 1 && r <= 2;
                    return rating == null || r == rating;
                })
                .filter(review -> visibilityFilter == null || review.isVisible() == visibilityFilter)
                .filter(review -> query.isEmpty() || matchesSearch(review, query))
                .map(this::toView)
                .toList();
    }

    @Transactional(readOnly = true)
    public AdminReviewStats getAdminReviewStats() {
        List<DanhGia> all = danhGiaRepository.findAll();
        long total = all.size();
        long sum = 0L;
        long fiveStar = 0L;
        long lowRating = 0L;
        long hidden = 0L;
        long pendingReply = 0L;
        for (DanhGia review : all) {
            int r = review.getRating() == null ? 0 : review.getRating();
            sum += r;
            if (r == 5) fiveStar++;
            if (r >= 1 && r <= 2) lowRating++;
            if (!review.isVisible()) hidden++;
            if (review.getAdminReply() == null || review.getAdminReply().isBlank()) pendingReply++;
        }
        double average = total == 0 ? 0.0 : Math.round((sum * 10.0) / total) / 10.0;
        return new AdminReviewStats(total, average, fiveStar, lowRating, hidden, pendingReply);
    }

    @Transactional
    public boolean toggleVisibility(Long reviewId) {
        DanhGia review = danhGiaRepository.findById(reviewId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy đánh giá."));
        review.setVisible(!review.isVisible());
        return review.isVisible();
    }

    @Transactional
    public void replyToReview(Long reviewId, String reply) {
        DanhGia review = danhGiaRepository.findById(reviewId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy đánh giá."));
        String trimmed = reply == null ? "" : reply.trim();
        if (trimmed.length() > 1000) {
            throw new IllegalArgumentException("Nội dung phản hồi không được vượt quá 1000 ký tự.");
        }
        if (trimmed.isEmpty()) {
            review.setAdminReply(null);
            review.setRepliedAt(null);
        } else {
            review.setAdminReply(trimmed);
            review.setRepliedAt(LocalDateTime.now());
        }
    }

    @Transactional
    public void deleteReviewByAdmin(Long reviewId) {
        DanhGia review = danhGiaRepository.findById(reviewId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy đánh giá."));
        danhGiaRepository.delete(review);
    }

    private Boolean parseVisibility(String visibility) {
        if (visibility == null || visibility.isBlank()) return null;
        return switch (visibility.trim().toLowerCase(Locale.ROOT)) {
            case "visible" -> Boolean.TRUE;
            case "hidden" -> Boolean.FALSE;
            default -> null;
        };
    }

    private boolean matchesSearch(DanhGia review, String query) {
        return contains(review.getProduct().getTenSanPham(), query)
                || contains(review.getUser().getFullName(), query)
                || contains(review.getUser().getEmail(), query)
                || contains(review.getComment(), query)
                || contains(review.getAdminReply(), query);
    }

    private boolean contains(String value, String query) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(query);
    }

    private ProductReviewView toView(DanhGia review) {
        User customer = review.getUser();
        SanPham product = review.getProduct();
        boolean edited = review.getUpdatedAt() != null && review.getCreatedAt() != null
                && review.getUpdatedAt().isAfter(review.getCreatedAt().plusSeconds(1));
        return new ProductReviewView(
                review.getId(),
                product.getId(),
                product.getTenSanPham(),
                product.getImageUrl(),
                customer.getId(),
                customer.getFullName(),
                customer.getEmail(),
                initials(customer.getFullName()),
                review.getRating() == null ? 0 : review.getRating(),
                review.getComment(),
                review.isVerifiedPurchase(),
                review.isVisible(),
                review.getAdminReply(),
                review.getCreatedAt() == null ? "" : review.getCreatedAt().format(DATE_FORMAT),
                review.getUpdatedAt() == null ? "" : review.getUpdatedAt().format(DATE_FORMAT),
                review.getRepliedAt() == null ? null : review.getRepliedAt().format(DATE_FORMAT),
                edited
        );
    }

    private String initials(String fullName) {
        if (fullName == null || fullName.isBlank()) return "KH";
        String[] parts = fullName.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase(Locale.ROOT);
        }
        return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1)).toUpperCase(Locale.ROOT);
    }

    private User findUser(String email) {
        return userRepository.findByEmail(normalizeEmail(email))
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản khách hàng."));
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
