package com.mdsbespoke.tailor.customer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Local development only: the code is written to the server log instead of being emailed. */
@Component
@Profile("local")
class LoggingCodeSender implements CodeSender {

    private static final Logger log = LoggerFactory.getLogger(LoggingCodeSender.class);

    @Override
    public void send(String email, String code) {
        log.info("Sign-in code for {} is {} (local profile: not emailed)", email, code);
    }
}
