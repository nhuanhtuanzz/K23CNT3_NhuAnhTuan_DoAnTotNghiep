package com.electromart.service;

import com.electromart.entity.Role;
import com.electromart.entity.User;
import com.electromart.entity.UserRole;
import com.electromart.repository.RoleRepository;
import com.electromart.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;

    public UserService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            EmailService emailService) {

        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
    }

    @Transactional
    public void register(
            String fullName,
            String email,
            String password,
            String phone,
            String address) {

        String normalizedEmail = email.trim().toLowerCase();

        if (userRepository.findByEmail(normalizedEmail).isPresent()) {
            throw new IllegalArgumentException(
                    "Email này đã được sử dụng.");
        }

        Role customerRole = roleRepository.findByTenRole(UserRole.CUSTOMER.name())
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Không tìm thấy vai trò CUSTOMER trong database."));

        User user = new User();

        user.setFullName(fullName.trim());
        user.setEmail(normalizedEmail);
        user.setPassword(passwordEncoder.encode(password));
        user.setPhone(
                phone == null || phone.isBlank() ? null : phone.trim());
        user.setAddress(
                address == null || address.isBlank() ? null : address.trim());
        user.setRole(customerRole);
        user.setActive(true);
        user.setEmailDaXacThuc(false);

        userRepository.save(user);
    }

    @Transactional
    public void processForgotPassword(String email, String appBaseUrl) {
        String normalizedEmail = email.trim().toLowerCase();
        Optional<User> userOptional = userRepository.findByEmail(normalizedEmail);

        if (userOptional.isPresent()) {
            User user = userOptional.get();
            String token = UUID.randomUUID().toString();
            user.setResetPasswordToken(token);
            user.setTokenExpiryDate(LocalDateTime.now().plusMinutes(15));
            userRepository.save(user);

            String resetLink = appBaseUrl + "/reset-password?token=" + token;
            emailService.sendResetPasswordEmail(user.getEmail(), resetLink);
        }
    }

    public boolean validatePasswordResetToken(String token) {
        if (token == null || token.isBlank()) {
            return false;
        }

        Optional<User> userOptional = userRepository.findByResetPasswordToken(token);
        if (userOptional.isEmpty()) {
            return false;
        }

        User user = userOptional.get();
        if (user.getTokenExpiryDate() == null || user.getTokenExpiryDate().isBefore(LocalDateTime.now())) {
            return false;
        }

        return true;
    }

    @Transactional
    public void resetPassword(String token, String newPassword) {
        if (!validatePasswordResetToken(token)) {
            throw new IllegalArgumentException("Liên kết đặt lại mật khẩu không hợp lệ hoặc đã hết hạn.");
        }

        User user = userRepository.findByResetPasswordToken(token)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy thông tin tài khoản hợp lệ."));

        user.setPassword(passwordEncoder.encode(newPassword));
        user.setResetPasswordToken(null);
        user.setTokenExpiryDate(null);
        userRepository.save(user);
    }
}
