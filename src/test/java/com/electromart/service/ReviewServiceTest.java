package com.electromart.service;

import com.electromart.entity.DanhGia;
import com.electromart.entity.OrderStatus;
import com.electromart.entity.SanPham;
import com.electromart.entity.User;
import com.electromart.repository.ChiTietDonHangRepository;
import com.electromart.repository.DanhGiaRepository;
import com.electromart.repository.SanPhamRepository;
import com.electromart.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReviewServiceTest {

    @Mock private DanhGiaRepository danhGiaRepository;
    @Mock private SanPhamRepository sanPhamRepository;
    @Mock private UserRepository userRepository;
    @Mock private ChiTietDonHangRepository chiTietDonHangRepository;
    @InjectMocks private ReviewService reviewService;

    private User customer;
    private SanPham product;

    @BeforeEach
    void setUp() {
        customer = new User();
        customer.setId(7L);
        customer.setFullName("Nguyễn Văn A");
        customer.setEmail("buyer@example.com");

        product = new SanPham();
        product.setId(12L);
        product.setTenSanPham("Tai nghe Bluetooth");
        product.setIsActive(true);
    }

    @Test
    void submitReviewMarksVerifiedPurchaseWhenCompletedOrderExists() {
        when(userRepository.findByEmail("buyer@example.com")).thenReturn(Optional.of(customer));
        when(sanPhamRepository.findByIdAndIsActiveTrue(12L)).thenReturn(Optional.of(product));
        when(chiTietDonHangRepository.existsByOrder_User_IdAndOrder_StatusAndProduct_Id(7L, OrderStatus.COMPLETED, 12L))
                .thenReturn(true);
        when(danhGiaRepository.findByProduct_IdAndUser_Id(12L, 7L)).thenReturn(Optional.empty());

        reviewService.submitReview("buyer@example.com", 12L, 5, "  Âm thanh rất tốt  ");

        ArgumentCaptor<DanhGia> captor = ArgumentCaptor.forClass(DanhGia.class);
        verify(danhGiaRepository).save(captor.capture());
        assertEquals(5, captor.getValue().getRating());
        assertEquals("Âm thanh rất tốt", captor.getValue().getComment());
        assertTrue(captor.getValue().isVerifiedPurchase());
        assertTrue(captor.getValue().isVisible());
    }

    @Test
    void submitReviewUpdatesExistingReviewInsteadOfDuplicating() {
        DanhGia existing = new DanhGia();
        existing.setId(100L);
        existing.setProduct(product);
        existing.setUser(customer);
        existing.setRating(3);
        existing.setComment("Bình thường");
        existing.setVisible(true);

        when(userRepository.findByEmail("buyer@example.com")).thenReturn(Optional.of(customer));
        when(sanPhamRepository.findByIdAndIsActiveTrue(12L)).thenReturn(Optional.of(product));
        when(chiTietDonHangRepository.existsByOrder_User_IdAndOrder_StatusAndProduct_Id(7L, OrderStatus.COMPLETED, 12L))
                .thenReturn(false);
        when(danhGiaRepository.findByProduct_IdAndUser_Id(12L, 7L)).thenReturn(Optional.of(existing));

        reviewService.submitReview("buyer@example.com", 12L, 4, "Dùng ổn sau một tuần");

        verify(danhGiaRepository).save(existing);
        assertEquals(4, existing.getRating());
        assertEquals("Dùng ổn sau một tuần", existing.getComment());
    }

    @Test
    void submitReviewRejectsInvalidRating() {
        assertThrows(IllegalArgumentException.class,
                () -> reviewService.submitReview("buyer@example.com", 12L, 6, "Quá tốt"));
        verify(danhGiaRepository, never()).save(any());
    }

    @Test
    void calculatesRatingSummaryBreakdownCorrectly() {
        when(danhGiaRepository.countVisibleRatingsByProductId(12L)).thenReturn(List.of(
                new Object[]{5, 3L},
                new Object[]{4, 1L}
        ));

        var summary = reviewService.getProductRatingSummary(12L);

        assertEquals(4.8, summary.averageRating());
        assertEquals(4L, summary.totalReviews());
        assertEquals(3L, summary.starCounts().get(5));
        assertEquals(75, summary.starPercentages().get(5));
        assertEquals(25, summary.starPercentages().get(4));
        assertEquals(0, summary.starPercentages().get(1));
    }

    @Test
    void adminFiltersToggleVisibilityAndReplyWork() {
        DanhGia fiveStar = new DanhGia();
        fiveStar.setId(1L);
        fiveStar.setProduct(product);
        fiveStar.setUser(customer);
        fiveStar.setRating(5);
        fiveStar.setComment("Tuyệt vời");
        fiveStar.setVisible(true);
        fiveStar.setCreatedAt(LocalDateTime.now());
        fiveStar.setUpdatedAt(LocalDateTime.now());

        DanhGia lowStarHidden = new DanhGia();
        lowStarHidden.setId(2L);
        lowStarHidden.setProduct(product);
        lowStarHidden.setUser(customer);
        lowStarHidden.setRating(2);
        lowStarHidden.setComment("Pin hơi yếu");
        lowStarHidden.setVisible(false);
        lowStarHidden.setCreatedAt(LocalDateTime.now());
        lowStarHidden.setUpdatedAt(LocalDateTime.now());

        when(danhGiaRepository.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(fiveStar, lowStarHidden));
        when(danhGiaRepository.findById(1L)).thenReturn(Optional.of(fiveStar));

        var lowOnly = reviewService.getAdminReviews(null, true, "", "");
        assertEquals(1, lowOnly.size());
        assertEquals(2L, lowOnly.get(0).id());

        var hiddenOnly = reviewService.getAdminReviews(null, false, "hidden", "pin");
        assertEquals(1, hiddenOnly.size());

        boolean newVisibility = reviewService.toggleVisibility(1L);
        assertFalse(newVisibility);

        reviewService.replyToReview(1L, "Cảm ơn bạn đã tin tưởng ElectroMart!");
        assertEquals("Cảm ơn bạn đã tin tưởng ElectroMart!", fiveStar.getAdminReply());
        assertNotNull(fiveStar.getRepliedAt());
    }
}
