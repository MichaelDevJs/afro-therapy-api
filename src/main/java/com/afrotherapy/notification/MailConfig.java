package com.afrotherapy.notification;

import com.afrotherapy.config.AfroTherapyProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.util.StringUtils;

@Configuration
public class MailConfig {

    @Bean
    public MailGateway mailGateway(
            ObjectProvider<JavaMailSender> mailSenders,
            AfroTherapyProperties properties,
            Environment environment
    ) {
        JavaMailSender mailSender = mailSenders.getIfAvailable();
        if (mailSender != null && StringUtils.hasText(environment.getProperty("spring.mail.host"))) {
            return new SmtpMailGateway(mailSender, properties);
        }
        return new UnconfiguredMailGateway();
    }
}
