package com.mdsbespoke.tailor.order;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Local development only: the email is written to the server log instead of being sent. */
@Component
@Profile("local")
class LoggingOrderMailer implements OrderMailer {

    private static final Logger log = LoggerFactory.getLogger(LoggingOrderMailer.class);

    @Override
    public void send(String to, String subject, String text) {
        log.info("Email to {} (local profile: not sent)\nSubject: {}\n{}", to, subject, text);
    }
}
