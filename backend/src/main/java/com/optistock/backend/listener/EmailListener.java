package com.optistock.backend.listener;

import com.optistock.backend.dto.EmailPayload;
import com.optistock.backend.service.EmailService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class EmailListener {

    private static final Logger log = LoggerFactory.getLogger(EmailListener.class);

    @Autowired
    private EmailService emailService;

    @RabbitListener(queues = "${optistock.rabbitmq.queue.email}")
    public void receiveEmail(EmailPayload payload) {
        log.info("📩 [RABBITMQ CONSUMER] Nhận được yêu cầu gửi email từ Queue cho: {}", payload.getTo());
        try {
            emailService.sendEmailDirectly(payload.getTo(), payload.getSubject(), payload.getBody());
            log.info("✅ [RABBITMQ CONSUMER] Gửi email thành công tới: {}", payload.getTo());
        } catch (Exception e) {
            log.error("❌ [RABBITMQ CONSUMER] Lỗi khi xử lý gửi email tới {}: {}", payload.getTo(), e.getMessage());
            // Re-throw để RabbitMQ ghi nhận lỗi và hỗ trợ cơ chế retry/re-queue
            throw e;
        }
    }
}
