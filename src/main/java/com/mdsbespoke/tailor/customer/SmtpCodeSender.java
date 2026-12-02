package com.mdsbespoke.tailor.customer;

import com.mdsbespoke.tailor.config.AppProperties;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Profile;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * Emails the code through the SMTP server configured with spring.mail.* (any provider: Amazon SES,
 * Brevo, Resend...). The code is never logged outside local development.
 */
@Component
@Profile("!local")
class SmtpCodeSender implements CodeSender {

    private final ObjectProvider<JavaMailSender> mailSender;
    private final AppProperties properties;

    SmtpCodeSender(ObjectProvider<JavaMailSender> mailSender, AppProperties properties) {
        this.mailSender = mailSender;
        this.properties = properties;
    }

    @Override
    public void send(String email, String code) {
        JavaMailSender sender = mailSender.getIfAvailable();
        String from = properties.mail() == null ? null : properties.mail().from();
        if (sender == null || !StringUtils.hasText(from)) {
            throw new IllegalStateException("Email is not configured (spring.mail.host and app.mail.from)");
        }
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(email);
        message.setSubject(code + " is your MDs Bespoke Tailor sign-in code");
        message.setText("""
                Your sign-in code is %s

                It works once and expires in %d minutes. If you did not ask for it, you can ignore this email.

                MDs Bespoke Tailor
                """.formatted(code, CustomerAuthService.CODE_LIFETIME.toMinutes()));
        sender.send(message);
    }
}
