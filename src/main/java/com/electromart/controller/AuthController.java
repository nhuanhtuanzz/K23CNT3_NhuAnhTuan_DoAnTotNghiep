package com.electromart.controller;

import com.electromart.dto.RegisterDto;
import com.electromart.repository.DanhMucRepository;
import com.electromart.repository.SanPhamRepository;
import com.electromart.repository.UserRepository;
import com.electromart.service.UserService;
import com.electromart.service.admin.ProductAdminService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import org.springframework.stereotype.Controller;
import org.springframework.data.domain.Sort;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@Controller
public class AuthController {

    private final UserService userService;
    private final ProductAdminService productAdminService;
    private final DanhMucRepository danhMucRepository;
    private final SanPhamRepository sanPhamRepository;
    private final UserRepository userRepository;

    public AuthController(
            UserService userService,
            ProductAdminService productAdminService,
            DanhMucRepository danhMucRepository,
            SanPhamRepository sanPhamRepository,
            UserRepository userRepository) {

        this.userService = userService;
        this.productAdminService = productAdminService;
        this.danhMucRepository = danhMucRepository;
        this.sanPhamRepository = sanPhamRepository;
        this.userRepository = userRepository;
    }

    // Trang chủ
    @GetMapping("/")
    public String index(Model model) {

        // Danh sách danh mục
        model.addAttribute(
                "categories",
                danhMucRepository.findAll(Sort.by("tenDanhMuc"))
        );

        // 8 sản phẩm nổi bật
        model.addAttribute(
                "featuredProducts",
                sanPhamRepository.findAll()
                        .stream()
                        .filter(sp -> Boolean.TRUE.equals(sp.getIsActive()))
                        .filter(sp -> sp.getSoLuongKho() != null
                                && sp.getSoLuongKho() > 0)
                        .limit(8)
                        .toList()
        );

        return "storefront/home";
    }

    // Đăng nhập
    @GetMapping("/login")
    public String login() {
        return "auth/login";
    }

    // Hiển thị form đăng ký
    @GetMapping("/register")
    public String showRegisterForm(Model model) {
        model.addAttribute("registerDto", new RegisterDto());
        return "auth/register";
    }

    // Xử lý đăng ký
    @PostMapping("/register")
    public String register(
            @Valid @ModelAttribute("registerDto") RegisterDto registerDto,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            return "auth/register";
        }

        if (!registerDto.getPassword().equals(registerDto.getConfirmPassword())) {
            bindingResult.rejectValue(
                    "confirmPassword",
                    "error.registerDto",
                    "Mật khẩu xác nhận không khớp."
            );
            return "auth/register";
        }

        try {
            userService.register(
                    registerDto.getFullName(),
                    registerDto.getEmail(),
                    registerDto.getPassword(),
                    registerDto.getPhone(),
                    registerDto.getAddress()
            );

            redirectAttributes.addFlashAttribute(
                    "success",
                    "Đăng ký thành công. Hãy đăng nhập bằng tài khoản mới."
            );

            return "redirect:/login";

        } catch (IllegalArgumentException | IllegalStateException e) {
            model.addAttribute("error", e.getMessage());
            return "auth/register";

        } catch (Exception e) {
            model.addAttribute(
                    "error",
                    "Đã xảy ra lỗi trong quá trình đăng ký. Vui lòng thử lại."
            );
            return "auth/register";
        }
    }

    // Hiển thị form quên mật khẩu
    @GetMapping("/forgot-password")
    public String showForgotPasswordForm() {
        return "auth/forgot-password";
    }

    // Xử lý quên mật khẩu
    @PostMapping("/forgot-password")
    public String processForgotPassword(
            @RequestParam String email,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {

        if (email == null || email.isBlank()) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    "Vui lòng nhập địa chỉ email."
            );
            return "redirect:/forgot-password";
        }

        String baseUrl = request.getScheme() + "://" + request.getServerName();

        if ((request.getScheme().equals("http") && request.getServerPort() != 80)
                || (request.getScheme().equals("https") && request.getServerPort() != 443)) {
            baseUrl += ":" + request.getServerPort();
        }

        userService.processForgotPassword(email, baseUrl);

        redirectAttributes.addFlashAttribute(
                "success",
                "Nếu địa chỉ email tồn tại trong hệ thống, hướng dẫn đặt lại mật khẩu đã được gửi đến hòm thư của bạn."
        );

        return "redirect:/forgot-password";
    }

    // Hiển thị form đặt lại mật khẩu
    @GetMapping("/reset-password")
    public String showResetPasswordForm(
            @RequestParam(required = false) String token,
            Model model) {

        if (token == null || !userService.validatePasswordResetToken(token)) {
            model.addAttribute(
                    "error",
                    "Đường dẫn đặt lại mật khẩu không hợp lệ hoặc đã hết hạn."
            );
            return "auth/reset-password";
        }

        model.addAttribute("token", token);
        return "auth/reset-password";
    }

    // Xử lý đặt lại mật khẩu
    @PostMapping("/reset-password")
    public String processResetPassword(
            @RequestParam String token,
            @RequestParam String password,
            @RequestParam String confirmPassword,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (token == null || !userService.validatePasswordResetToken(token)) {
            model.addAttribute(
                    "error",
                    "Đường dẫn đặt lại mật khẩu không hợp lệ hoặc đã hết hạn."
            );
            return "auth/reset-password";
        }

        if (password == null || password.length() < 8) {
            model.addAttribute("token", token);
            model.addAttribute(
                    "error",
                    "Mật khẩu mới phải có ít nhất 8 ký tự."
            );
            return "auth/reset-password";
        }

        if (!password.equals(confirmPassword)) {
            model.addAttribute("token", token);
            model.addAttribute(
                    "error",
                    "Mật khẩu xác nhận không khớp."
            );
            return "auth/reset-password";
        }

        try {
            userService.resetPassword(token, password);

            redirectAttributes.addFlashAttribute(
                    "success",
                    "Đặt lại mật khẩu thành công! Vui lòng đăng nhập bằng mật khẩu mới."
            );

            return "redirect:/login";

        } catch (Exception e) {
            model.addAttribute("token", token);
            model.addAttribute("error", e.getMessage());
            return "auth/reset-password";
        }
    }

    // Trang home phụ
    @GetMapping("/home")
    public String home() {
        return "redirect:/";
    }

    // Tài khoản khách hàng
    @GetMapping("/customer/account")
    public String customerAccount(Authentication authentication, Model model) {
        model.addAttribute("categories", danhMucRepository.findAll(Sort.by("tenDanhMuc")));
        model.addAttribute("customer", userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy tài khoản.")));
        return "customer/account";
    }

}
