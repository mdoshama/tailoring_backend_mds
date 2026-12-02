package com.mdsbespoke.tailor.order;

import com.mdsbespoke.tailor.config.AppProperties;
import java.math.BigDecimal;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Profile;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/** Emails the confirmation through the SMTP server configured with spring.mail.* (the same one sign-in codes use). */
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
    public void sendConfirmation(CustomerOrder order, String itemTitle, String orderUrl) {
        JavaMailSender sender = mailSender.getIfAvailable();
        String from = properties.mail() == null ? null : properties.mail().from();
        if (sender == null || !StringUtils.hasText(from)) {
            throw new IllegalStateException("Email is not configured (spring.mail.host and app.mail.from)");
        }
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(order.getContactEmail());
        message.setSubject("Your MDs Bespoke Tailor order " + order.getOrderNumber());
        message.setText("""
                Thank you. Your order %s is with your tailor.

                %s
                Subtotal: %s
                Sales tax: %s
                Delivery: %s
                %s: %s

                What happens next: your tailor checks every detail of your design and measurements and
                contacts you before any cloth is cut.

                Follow your order here:
                %s

                MDs Bespoke Tailor
                """.formatted(order.getOrderNumber(), itemTitle, money(order, order.getSubtotal()),
                money(order, order.getTaxAmount()),
                order.getShippingAmount().signum() == 0 ? "Free" : money(order, order.getShippingAmount()),
                order.getPaymentStatus() == PaymentStatus.PAID ? "Total paid" : "To pay in cash on delivery",
                money(order, order.getTotal()), orderUrl));
        sender.send(message);
    }

    private static String money(CustomerOrder order, BigDecimal amount) {
        return order.getCurrency() + " " + amount.toPlainString();
    }
}
