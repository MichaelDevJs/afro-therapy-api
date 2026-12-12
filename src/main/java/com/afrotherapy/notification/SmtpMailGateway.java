package com.afrotherapy.notification;

import com.afrotherapy.config.AfroTherapyProperties;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.util.StringUtils;

public class SmtpMailGateway implements MailGateway {

    private final JavaMailSender mailSender;
    private final AfroTherapyProperties properties;

    public SmtpMailGateway(JavaMailSender mailSender, AfroTherapyProperties properties) {
        this.mailSender = mailSender;
        this.properties = properties;
    }

    @Override
    public boolean enabled() {
        return StringUtils.hasText(properties.mail().from());
    }

    @Override
    public void send(String to, String subject, String text) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(properties.mail().from());
        message.setTo(to);
        message.setSubject(subject);
        message.setText(text);
        mailSender.send(message);
    }
}
