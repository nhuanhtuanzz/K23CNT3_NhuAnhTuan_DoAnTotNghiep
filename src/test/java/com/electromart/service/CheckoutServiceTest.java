package com.electromart.service;

import com.electromart.dto.CheckoutForm;
import com.electromart.entity.CartItem;
import com.electromart.entity.ChiTietDonHang;
import com.electromart.entity.DonHang;
import com.electromart.entity.PhuongThucThanhToan;
import com.electromart.entity.ThanhToan;
import com.electromart.entity.SanPham;
import com.electromart.entity.User;
import com.electromart.repository.CartItemRepository;
import com.electromart.repository.ChiTietDonHangRepository;
import com.electromart.repository.DonHangRepository;
import com.electromart.repository.PhuongThucThanhToanRepository;
import com.electromart.repository.SanPhamRepository;
import com.electromart.repository.ThanhToanRepository;
import com.electromart.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CheckoutServiceTest {
    @Mock private CartItemRepository cartItemRepository;
    @Mock private UserRepository userRepository;
    @Mock private SanPhamRepository sanPhamRepository;
    @Mock private DonHangRepository donHangRepository;
    @Mock private ChiTietDonHangRepository chiTietDonHangRepository;
    @Mock private PhuongThucThanhToanRepository phuongThucThanhToanRepository;
    @Mock private ThanhToanRepository thanhToanRepository;
    @InjectMocks private CheckoutService checkoutService;

    private User user;
    private SanPham product;
    private CartItem cartItem;
    private CheckoutForm form;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(7L);
        user.setEmail("buyer@example.com");

        product = new SanPham();
        product.setId(12L);
        product.setTenSanPham("Tai nghe thử nghiệm");
        product.setGia(new BigDecimal("125000.00"));
        product.setSoLuongKho(8);
        product.setIsActive(true);

        cartItem = new CartItem();
        cartItem.setId(21L);
        cartItem.setUser(user);
        cartItem.setProduct(product);
        cartItem.setQuantity(2);

        form = new CheckoutForm();
        form.setRecipientName("Người nhận");
        form.setRecipientPhone("0900000000");
        form.setShippingAddress("Địa chỉ nhận hàng");
        form.setNote("Giao giờ hành chính");

        lenient().when(userRepository.findByEmailForUpdate("buyer@example.com")).thenReturn(Optional.of(user));
        lenient().when(phuongThucThanhToanRepository.findByMaPhuongThucAndTrangThaiTrue("COD"))
                .thenReturn(Optional.of(new PhuongThucThanhToan()));
        lenient().when(cartItemRepository.lockForCheckout(7L)).thenReturn(new ArrayList<>(List.of(cartItem)));
        lenient().when(sanPhamRepository.findActiveByIdForUpdate(12L)).thenReturn(Optional.of(product));
        lenient().when(donHangRepository.saveAndFlush(any(DonHang.class))).thenAnswer(invocation -> {
            DonHang order = invocation.getArgument(0);
            order.setId(42L);
            return order;
        });
    }

    @Test
    void createsOrderAtCurrentPriceAndReducesStock() {
        Long orderId = checkoutService.placeOrder("buyer@example.com", form);

        assertEquals(42L, orderId);
        assertEquals(6, product.getSoLuongKho());
        ArgumentCaptor<DonHang> orderCaptor = ArgumentCaptor.forClass(DonHang.class);
        verify(donHangRepository).saveAndFlush(orderCaptor.capture());
        assertEquals(new BigDecimal("250000.00"), orderCaptor.getValue().getTotalAmount());

        ArgumentCaptor<ChiTietDonHang> lineCaptor = ArgumentCaptor.forClass(ChiTietDonHang.class);
        verify(chiTietDonHangRepository).save(lineCaptor.capture());
        assertEquals(2, lineCaptor.getValue().getQuantity());
        assertEquals(new BigDecimal("125000.00"), lineCaptor.getValue().getUnitPrice());
        assertEquals(new BigDecimal("250000.00"), lineCaptor.getValue().getSubtotal());
        verify(cartItemRepository).deleteByUser_Id(7L);
        ArgumentCaptor<ThanhToan> paymentCaptor = ArgumentCaptor.forClass(ThanhToan.class);
        verify(thanhToanRepository).save(paymentCaptor.capture());
        assertEquals(new BigDecimal("250000.00"), paymentCaptor.getValue().getAmount());
        assertEquals(com.electromart.entity.PaymentStatus.PENDING, paymentCaptor.getValue().getStatus());
    }

    @Test
    void rejectsInsufficientStockBeforeWritingOrder() {
        product.setSoLuongKho(1);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> checkoutService.placeOrder("buyer@example.com", form));

        assertTrue(error.getMessage().contains("không còn đủ"));
        verify(donHangRepository, never()).saveAndFlush(any(DonHang.class));
        verify(chiTietDonHangRepository, never()).save(any(ChiTietDonHang.class));
        verify(cartItemRepository, never()).deleteByUser_Id(anyLong());
    }

    @Test
    void rejectsAnEmptyCart() {
        when(cartItemRepository.lockForCheckout(7L)).thenReturn(new ArrayList<>());

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> checkoutService.placeOrder("buyer@example.com", form));

        assertEquals("Giỏ hàng đang trống.", error.getMessage());
        verify(donHangRepository, never()).saveAndFlush(any(DonHang.class));
    }

    @Test
    void resumesAbandonedPendingVnpayOrderWithFreshTransaction() {
        DonHang order = new DonHang();
        order.setId(42L);
        order.setUser(user);
        order.setTotalAmount(new BigDecimal("250000.00"));
        order.setStatus(com.electromart.entity.OrderStatus.PENDING);

        PhuongThucThanhToan vnpay = new PhuongThucThanhToan();
        vnpay.setMaPhuongThuc("VNPAY");
        vnpay.setTenPhuongThuc("VNPay");

        ThanhToan abandoned = new ThanhToan();
        abandoned.setOrder(order);
        abandoned.setPhuongThuc(vnpay);
        abandoned.setStatus(com.electromart.entity.PaymentStatus.PENDING);

        when(donHangRepository.findByIdForUpdate(42L)).thenReturn(Optional.of(order));
        when(thanhToanRepository.existsByOrder_IdAndStatus(42L, com.electromart.entity.PaymentStatus.SUCCESS))
                .thenReturn(false);
        when(thanhToanRepository.findFirstByOrder_IdOrderByCreatedAtDescIdDesc(42L))
                .thenReturn(Optional.of(abandoned));
        when(thanhToanRepository.saveAndFlush(any(ThanhToan.class))).thenAnswer(invocation -> {
            ThanhToan created = invocation.getArgument(0);
            setFieldId(created, 99L);
            return created;
        });

        Long newPaymentId = checkoutService.retryVnpayPayment("buyer@example.com", 42L);

        assertEquals(99L, newPaymentId);
        assertEquals(com.electromart.entity.PaymentStatus.FAILED, abandoned.getStatus());
        verify(thanhToanRepository).saveAndFlush(any(ThanhToan.class));
    }

    @Test
    void rejectsRetryWhenOrderAlreadyHasSuccessfulPayment() {
        DonHang order = new DonHang();
        order.setId(42L);
        order.setUser(user);
        order.setStatus(com.electromart.entity.OrderStatus.PENDING);

        when(donHangRepository.findByIdForUpdate(42L)).thenReturn(Optional.of(order));
        when(thanhToanRepository.existsByOrder_IdAndStatus(42L, com.electromart.entity.PaymentStatus.SUCCESS))
                .thenReturn(true);

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> checkoutService.retryVnpayPayment("buyer@example.com", 42L));

        assertEquals("Đơn hàng này đã được thanh toán.", error.getMessage());
        verify(thanhToanRepository, never()).saveAndFlush(any(ThanhToan.class));
    }

    private void setFieldId(ThanhToan payment, Long id) {
        try {
            var field = ThanhToan.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(payment, id);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }
}
