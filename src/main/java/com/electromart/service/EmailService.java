package com.electromart.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;

    public EmailService(ObjectProvider<JavaMailSender> mailSenderProvider) {
        this.mailSender = mailSenderProvider.getIfAvailable();
    }

    public void sendResetPasswordEmail(String toEmail, String resetLink) {
        log.info("=================================================================================");
        log.info("📧 LIÊN KẾT ĐẶT LẠI MẬT KHẨU CHO EMAIL: {}", toEmail);
        log.info("🔗 LINK: {}", resetLink);
        log.info("=================================================================================");

        if (mailSender == null) {
            log.info("ℹ️ JavaMailSender chưa được kích hoạt SMTP. Bạn có thể click trực tiếp link trên console để đổi mật khẩu.");
            return;
        }

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(toEmail);
            message.setSubject("[ElectroMart] Yêu cầu đặt lại mật khẩu");
            message.setText("Xin chào,\n\n"
                    + "Hệ thống ElectroMart nhận được yêu cầu đặt lại mật khẩu cho tài khoản: " + toEmail + "\n\n"
                    + "Vui lòng truy cập đường link sau để tiến hành tạo mật khẩu mới (link có hiệu lực trong 15 phút):\n"
                    + resetLink + "\n\n"
                    + "Nếu bạn không thực hiện yêu cầu này, vui lòng bỏ qua email.\n\n"
                    + "Trân trọng,\n"
                    + "ElectroMart Team");

            mailSender.send(message);
            log.info("✅ Đã gửi email đặt lại mật khẩu thành công tới: {}", toEmail);
        } catch (Exception e) {
            log.warn("⚠️ Không thể gửi mail qua máy chủ SMTP ({}). Bạn vẫn có thể dùng link in ở console trên để đổi mật khẩu.", e.getMessage());
        }
    }
}
