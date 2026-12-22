package com.mdsbespoke.tailor.order;

import com.mdsbespoke.tailor.config.AppProperties;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Profile;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/** Sends order emails through the SMTP server configured with spring.mail.* (the same one sign-in codes use). */
@Component
@Profile("!local")
class SmtpOrderMailer implements OrderMailer {

    private final ObjectProvider<JavaMailSender> mailSender;
    private final AppProperties properties;

    SmtpOrderMailer(ObjectProvider<JavaMailSender> mailSender, AppProperties properties) {
        this.mailSender = mailSender;
        this.properties = properties;
    }

    @Override
    public void send(String to, String subject, String text) {
        JavaMailSender sender = mailSender.getIfAvailable();
        String from = properties.mail() == null ? null : properties.mail().from();
        if (sender == null || !StringUtils.hasText(from)) {
            throw new IllegalStateException("Email is not configured (spring.mail.host and app.mail.from)");
        }
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(to);
        message.setSubject(subject);
        message.setText(text);
        sender.send(message);
    }
}
