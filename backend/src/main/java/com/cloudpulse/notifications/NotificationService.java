package com.cloudpulse.notifications;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository repository;
    private final SimpMessagingTemplate messagingTemplate;
    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final boolean mailEnabled;
    private final String mailFrom;

    public NotificationService(
            NotificationRepository repository,
            SimpMessagingTemplate messagingTemplate,
            ObjectProvider<JavaMailSender> mailSenderProvider,
            @Value("${cloudpulse.mail.enabled:false}") boolean mailEnabled,
            @Value("${cloudpulse.mail.from:alerts@cloudpulse.ai}") String mailFrom
    ) {
        this.repository = repository;
        this.messagingTemplate = messagingTemplate;
        this.mailSenderProvider = mailSenderProvider;
        this.mailEnabled = mailEnabled;
        this.mailFrom = mailFrom;
    }

    @Transactional
    public Notification dispatch(Long userId, String title, String message, String severity, boolean sendEmail, String recipientEmail) {
        Notification saved = repository.save(new Notification(userId, title, message, severity));
        try {
            messagingTemplate.convertAndSend("/topic/notifications", saved);
        } catch (Exception ignored) {}

        if (sendEmail && mailEnabled && recipientEmail != null && !recipientEmail.isBlank()) {
            JavaMailSender sender = mailSenderProvider.getIfAvailable();
            if (sender != null) {
                try {
                    SimpleMailMessage mail = new SimpleMailMessage();
                    mail.setFrom(mailFrom);
                    mail.setTo(recipientEmail);
                    mail.setSubject("[CloudPulse AI - " + severity + "] " + title);
                    mail.setText(message);
                    sender.send(mail);
                } catch (Exception ex) {
                    log.warn("Email delivery failed for alert notification: {}", ex.getMessage());
                }
            }
        }
        return saved;
    }

    @Transactional(readOnly = true)
    public List<Notification> listForUser(Long userId) {
        return repository.findTop30ByUserIdOrUserIdIsNullOrderByCreatedAtDesc(userId);
    }

    @Transactional
    public void markRead(Long id) {
        repository.findById(id).ifPresent(n -> {
            n.setReadStatus(true);
            repository.save(n);
        });
    }

    @Transactional
    public void markAllRead(Long userId) {
        List<Notification> list = repository.findTop30ByUserIdOrUserIdIsNullOrderByCreatedAtDesc(userId);
        list.forEach(n -> n.setReadStatus(true));
        repository.saveAll(list);
    }
}
