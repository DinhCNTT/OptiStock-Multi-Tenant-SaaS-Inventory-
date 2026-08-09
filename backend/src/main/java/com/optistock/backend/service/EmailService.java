package com.optistock.backend.service;

import com.optistock.backend.dto.EmailPayload;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    @Autowired
    private JavaMailSender mailSender;

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Value("${optistock.rabbitmq.exchange.email}")
    private String exchangeName;

    @Value("${optistock.rabbitmq.routingkey.email}")
    private String routingKey;

    // Màu chủ đạo của thương hiệu (Vàng cam)
    private static final String BRAND_COLOR = "#F59E0B";
    private static final String BRAND_NAME = "OptiStock";

    /**
     * Gửi email OTP cho việc reset mật khẩu (Gửi vào Queue)
     */
    public void sendOtpEmail(String email, String otp) {
        try {
            String subject = " Mã xác thực OTP - " + BRAND_NAME;
            String htmlContent = """
                <!DOCTYPE html>
                <html>
                <body style="font-family: Arial, sans-serif; background-color: #f4f4f4; margin: 0; padding: 0;">
                    <div style="max-width: 600px; margin: 20px auto; background: #ffffff; border-radius: 8px; overflow: hidden; box-shadow: 0 4px 6px rgba(0,0,0,0.1);">
                        <div style="background-color: %s; padding: 20px; text-align: center;">
                            <h1 style="color: #ffffff; margin: 0; font-size: 24px;">%s</h1>
                        </div>
                        <div style="padding: 30px; color: #333333;">
                            <h2 style="text-align: center; color: #1F2937;">Yêu cầu đặt lại mật khẩu</h2>
                            <p>Xin chào,</p>
                            <p>Chúng tôi nhận được yêu cầu đặt lại mật khẩu cho tài khoản liên kết với email này. Dưới đây là mã OTP của bạn:</p>
                            
                            <div style="text-align: center; margin: 30px 0;">
                                <span style="display: inline-block; font-size: 32px; font-weight: bold; letter-spacing: 5px; color: %s; background: #FFF7ED; padding: 15px 30px; border: 2px dashed %s; border-radius: 8px;">
                                    %s
                                </span>
                            </div>
                            
                            <p>Mã này có hiệu lực trong vòng <strong>10 phút</strong>. Tuyệt đối không chia sẻ mã này cho bất kỳ ai.</p>
                            <p style="font-size: 13px; color: #666;">Nếu bạn không yêu cầu thay đổi mật khẩu, vui lòng bỏ qua email này.</p>
                        </div>
                        <div style="background-color: #f9fafb; padding: 20px; text-align: center; font-size: 12px; color: #9ca3af;">
                            <p>Email này được gửi tự động từ hệ thống %s. Vui lòng không trả lời.</p>
                        </div>
                    </div>
                </body>
                </html>
                """.formatted(BRAND_COLOR, BRAND_NAME, BRAND_COLOR, BRAND_COLOR, otp, BRAND_NAME);

            // Gửi lên RabbitMQ thay vì gửi trực tiếp
            EmailPayload payload = EmailPayload.builder()
                    .to(email)
                    .subject(subject)
                    .body(htmlContent)
                    .build();
            
            rabbitTemplate.convertAndSend(exchangeName, routingKey, payload);
            System.out.println("Queued OTP email task to RabbitMQ for: " + email);

        } catch (Exception e) {
            System.err.println("Failed to queue OTP email: " + e.getMessage());
            throw new RuntimeException("Failed to send OTP email", e);
        }
    }

    /**
     * Gửi email xác nhận đăng ký (Gửi vào Queue)
     */
    public void sendWelcomeEmail(String email, String fullName) {
        try {
            String subject = " Chào mừng bạn đến với " + BRAND_NAME + "!";
            String htmlContent = """
                <!DOCTYPE html>
                <html>
                <body style="font-family: Arial, sans-serif; background-color: #f4f4f4; margin: 0; padding: 0;">
                    <div style="max-width: 600px; margin: 20px auto; background: #ffffff; border-radius: 8px; overflow: hidden; box-shadow: 0 4px 6px rgba(0,0,0,0.1);">
                        <div style="background-color: %s; padding: 20px; text-align: center;">
                            <h1 style="color: #ffffff; margin: 0; font-size: 24px;">%s</h1>
                        </div>
                        <div style="padding: 30px; color: #333333;">
                            <h2 style="text-align: center; color: #1F2937;">Đăng ký thành công! 🎉</h2>
                            <p>Xin chào <strong>%s</strong>,</p>
                            <p>Cảm ơn bạn đã tin tưởng và lựa chọn <strong>%s</strong> để quản lý kho vận thông minh.</p>
                            <p>Tài khoản của bạn đã được kích hoạt. Bạn có thể đăng nhập ngay bây giờ để bắt đầu trải nghiệm.</p>
                            
                            <div style="text-align: center; margin: 30px 0;">
                                <a href="http://localhost:3000/login" style="background-color: %s; color: white; padding: 12px 24px; text-decoration: none; border-radius: 5px; font-weight: bold; font-size: 16px;">
                                    Đăng Nhập Ngay
                                </a>
                            </div>
                            
                            <p>Nếu bạn cần hỗ trợ, đừng ngần ngại liên hệ với chúng tôi qua email này.</p>
                        </div>
                        <div style="background-color: #f9fafb; padding: 20px; text-align: center; font-size: 12px; color: #9ca3af;">
                            <p>&copy; 2026 %s. All rights reserved.</p>
                        </div>
                    </div>
                </body>
                </html>
                """.formatted(BRAND_COLOR, BRAND_NAME, fullName, BRAND_NAME, BRAND_COLOR, BRAND_NAME);

            // Gửi lên RabbitMQ thay vì gửi trực tiếp
            EmailPayload payload = EmailPayload.builder()
                    .to(email)
                    .subject(subject)
                    .body(htmlContent)
                    .build();

            rabbitTemplate.convertAndSend(exchangeName, routingKey, payload);
            System.out.println("Queued Welcome email task to RabbitMQ for: " + email);

        } catch (Exception e) {
            System.err.println("Failed to queue welcome email: " + e.getMessage());
        }
    }

    /**
     * Gửi email thông báo thay đổi mật khẩu (Gửi vào Queue)
     */
    public void sendPasswordChangeEmail(String email, String fullName) {
        try {
            String subject = " Cảnh báo bảo mật: Mật khẩu đã thay đổi";
            String htmlContent = """
                <!DOCTYPE html>
                <html>
                <body style="font-family: Arial, sans-serif; background-color: #f4f4f4; margin: 0; padding: 0;">
                    <div style="max-width: 600px; margin: 20px auto; background: #ffffff; border-radius: 8px; overflow: hidden; box-shadow: 0 4px 6px rgba(0,0,0,0.1);">
                        <div style="background-color: %s; padding: 20px; text-align: center;">
                            <h1 style="color: #ffffff; margin: 0; font-size: 24px;">%s</h1>
                        </div>
                        <div style="padding: 30px; color: #333333;">
                            <div style="text-align: center; font-size: 40px; margin-bottom: 10px;">🔒</div>
                            <h2 style="text-align: center; color: #1F2937;">Mật khẩu đã được thay đổi</h2>
                            
                            <p>Xin chào <strong>%s</strong>,</p>
                            
                            <p>Chúng tôi gửi email này để xác nhận rằng mật khẩu tài khoản của bạn vừa được thay đổi thành công.</p>
                            
                            <div style="background-color: #f0fdf4; border-left: 4px solid #10b981; padding: 15px; margin: 20px 0; border-radius: 4px;">
                                <p style="margin: 0; font-size: 14px; color: #166534;">
                                    <strong>Nếu bạn thực hiện thay đổi này:</strong><br>
                                    Bạn có thể yên tâm bỏ qua email này.
                                </p>
                            </div>

                            <p style="color: #ef4444; font-weight: 600;">
                                ⚠️ Nếu bạn KHÔNG thực hiện thay đổi này?
                            </p>
                            <p>Tài khoản của bạn có thể đã bị xâm nhập. Vui lòng đặt lại mật khẩu ngay lập tức hoặc liên hệ với admin.</p>
                            
                            <div style="text-align: center; margin-top: 30px;">
                                <a href="http://localhost:3000/forgot-password" style="color: %s; font-weight: bold; text-decoration: underline;">
                                    Khôi phục tài khoản
                                </a>
                            </div>
                        </div>
                        <div style="background-color: #f9fafb; padding: 20px; text-align: center; font-size: 12px; color: #9ca3af;">
                            <p>Email bảo mật từ hệ thống %s.</p>
                        </div>
                    </div>
                </body>
                </html>
                """.formatted(BRAND_COLOR, BRAND_NAME, fullName, BRAND_COLOR, BRAND_NAME);

            // Gửi lên RabbitMQ thay vì gửi trực tiếp
            EmailPayload payload = EmailPayload.builder()
                    .to(email)
                    .subject(subject)
                    .body(htmlContent)
                    .build();

            rabbitTemplate.convertAndSend(exchangeName, routingKey, payload);
            System.out.println("Queued Password Change email task to RabbitMQ for: " + email);

        } catch (Exception e) {
            System.err.println("Failed to queue password change email: " + e.getMessage());
        }
    }

    /**
     * Gửi email lời mời join Tenant (Gửi vào Queue)
     */
    public void sendInvitationEmail(String toEmail, String subject, String htmlContent) {
        try {
            // Gửi lên RabbitMQ thay vì gửi trực tiếp
            EmailPayload payload = EmailPayload.builder()
                    .to(toEmail)
                    .subject(subject)
                    .body(htmlContent)
                    .build();

            rabbitTemplate.convertAndSend(exchangeName, routingKey, payload);
            System.out.println("Queued Invitation email task to RabbitMQ for: " + toEmail);

        } catch (Exception e) {
            System.err.println("Failed to queue invitation email: " + e.getMessage());
            throw new RuntimeException("Failed to send invitation email", e);
        }
    }

    /**
     * Thực hiện gửi email vật lý thông qua SMTP (được gọi bởi RabbitMQ Consumer)
     */
    public void sendEmailDirectly(String to, String subject, String body) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(body, true); // true = HTML

            mailSender.send(message);
            System.out.println("SMTP email sent successfully to: " + to);
        } catch (MessagingException e) {
            System.err.println("Failed to send SMTP email to: " + to + ". Error: " + e.getMessage());
            throw new RuntimeException("Failed to send SMTP email", e); // Throw exception để RabbitMQ thực hiện retry
        }
    }
}