package com.electromart;

import com.electromart.repository.CartItemRepository;
import com.electromart.repository.DanhGiaRepository;
import com.electromart.repository.DonHangRepository;
import com.electromart.repository.PhuongThucThanhToanRepository;
import com.electromart.repository.SanPhamRepository;
import com.electromart.repository.ThanhToanRepository;
import com.electromart.repository.UserRepository;
import com.electromart.entity.DonHang;
import com.electromart.entity.OrderStatus;
import com.electromart.entity.PaymentStatus;
import com.electromart.entity.PaymentType;
import com.electromart.entity.PhuongThucThanhToan;
import com.electromart.entity.ThanhToan;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@SpringBootTest
class ElectromartApplicationTests {
	@Autowired
	private CartItemRepository cartItemRepository;
	@Autowired
	private UserRepository userRepository;
	@Autowired
	private PhuongThucThanhToanRepository phuongThucThanhToanRepository;
	@Autowired
	private DonHangRepository donHangRepository;
	@Autowired
	private ThanhToanRepository thanhToanRepository;
	@Autowired
	private DanhGiaRepository danhGiaRepository;
	@Autowired
	private SanPhamRepository sanPhamRepository;
	@Autowired
	private WebApplicationContext webApplicationContext;

	@Test
	void contextLoads() {
	}

	@Test
	@Transactional
	void checkoutCartLockQueryRunsAgainstConfiguredDatabase() {
		Assertions.assertTrue(cartItemRepository.lockForCheckout(-1L).isEmpty());
	}

	@Test
	@Transactional
	void checkoutUserLockQueryRunsAgainstConfiguredDatabase() {
		Assertions.assertTrue(userRepository.findByEmailForUpdate("checkout-lock-test@example.invalid").isEmpty());
	}

	@Test
	void activeCashOnDeliveryMethodExistsInConfiguredDatabase() {
		Assertions.assertTrue(phuongThucThanhToanRepository
				.findByMaPhuongThucAndTrangThaiTrue("COD").isPresent());
	}

	@Test
	@Transactional
	void codPaymentCanBeSavedUsingExistingTables() {
		var user = userRepository.findAll().stream().findFirst().orElseThrow();
		PhuongThucThanhToan cod = phuongThucThanhToanRepository
				.findByMaPhuongThucAndTrangThaiTrue("COD").orElseThrow();
		DonHang order = new DonHang();
		order.setUser(user);
		order.setOrderDate(LocalDateTime.now());
		order.setTotalAmount(new BigDecimal("125000.00"));
		order.setShippingAddress("Test rollback address");
		order.setRecipientName("Test rollback recipient");
		order.setRecipientPhone("0900000000");
		order.setStatus(OrderStatus.PENDING);
		order = donHangRepository.saveAndFlush(order);

		ThanhToan payment = new ThanhToan();
		payment.setOrder(order);
		payment.setAmount(order.getTotalAmount());
		payment.setPhuongThuc(cod);
		payment.setPaymentType(PaymentType.FULL);
		payment.setStatus(PaymentStatus.PENDING);
		payment = thanhToanRepository.saveAndFlush(payment);

		Assertions.assertNotNull(payment.getId());
		Assertions.assertTrue(thanhToanRepository
				.findFirstByOrder_IdOrderByCreatedAtDesc(order.getId()).isPresent());
	}

	@Test
	@Transactional
	void reviewQueriesRunAgainstConfiguredDatabase() {
		Assertions.assertNotNull(danhGiaRepository.findAllByOrderByCreatedAtDesc());
		Assertions.assertTrue(danhGiaRepository.findByProduct_IdAndVisibleTrueOrderByCreatedAtDesc(-1L).isEmpty());
		Assertions.assertTrue(danhGiaRepository.countVisibleRatingsByProductId(-1L).isEmpty());
	}

	@Test
	@Transactional
	void productDetailRendersReviewFormAndStarPickerForCustomer() throws Exception {
		var product = sanPhamRepository.findAll().stream()
				.filter(p -> Boolean.TRUE.equals(p.getIsActive()))
				.findFirst()
				.orElseThrow();
		MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
		var auth = new UsernamePasswordAuthenticationToken(
				"buyer@example.com",
				"password",
				List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")));
		SecurityContextHolder.getContext().setAuthentication(auth);
		try {
			String html = mockMvc.perform(MockMvcRequestBuilders.get("/products/" + product.getId()).principal(auth))
					.andReturn()
					.getResponse()
					.getContentAsString();
			Assertions.assertTrue(html.contains("star-picker"), "Missing star-picker in rendered HTML");
			Assertions.assertTrue(html.contains("name=\"rating\""), "Missing rating radio inputs");
			Assertions.assertTrue(html.contains("Gửi đánh giá"), "Missing submit review button");

			String catalogHtml = mockMvc.perform(MockMvcRequestBuilders.get("/products").principal(auth))
					.andReturn()
					.getResponse()
					.getContentAsString();
			Assertions.assertTrue(catalogHtml.contains("Sản phẩm công nghệ"));

			var adminAuth = new UsernamePasswordAuthenticationToken(
					"nhutuan21102005@gmail.com",
					"password",
					List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
			SecurityContextHolder.getContext().setAuthentication(adminAuth);
			String adminReviewsHtml = mockMvc.perform(MockMvcRequestBuilders.get("/admin/reviews").principal(adminAuth))
					.andReturn()
					.getResponse()
					.getContentAsString();
			Assertions.assertTrue(adminReviewsHtml.contains("Quản lý đánh giá"));
		} finally {
			SecurityContextHolder.clearContext();
		}
	}

}
