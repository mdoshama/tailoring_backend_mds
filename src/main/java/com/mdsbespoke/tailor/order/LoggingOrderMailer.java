package com.mdsbespoke.tailor.order;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Local development only: the confirmation is noted in the server log instead of being emailed. */
@Component
@Profile("local")
class LoggingOrderMailer implements OrderMailer {

    private static final Logger log = LoggerFactory.getLogger(LoggingOrderMailer.class);

    @Override
    public void sendConfirmation(CustomerOrder order, String itemTitle, String orderUrl) {
        log.info("Order confirmation for {} ({}, {} {}) would be emailed to {} (local profile: not emailed)",
                order.getOrderNumber(), itemTitle, order.getCurrency(), order.getTotal(), order.getContactEmail());
    }
}
