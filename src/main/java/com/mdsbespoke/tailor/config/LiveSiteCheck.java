package com.mdsbespoke.tailor.config;

import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * On the live site, says once at start-up what is still missing for it to work for customers, in plain words in
 * the log. Nothing here stops the server: a shop with email not yet set up can still be opened by staff.
 */
@Component
@Profile("prod")
class LiveSiteCheck implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(LiveSiteCheck.class);

    private final AppProperties properties;
    private final ObjectProvider<JavaMailSender> mailSender;

    LiveSiteCheck(AppProperties properties, ObjectProvider<JavaMailSender> mailSender) {
        this.properties = properties;
        this.mailSender = mailSender;
    }

    @Override
    public void run(ApplicationArguments args) {
        List<String> missing = problems(properties, mailSender.getIfAvailable() != null);
        if (missing.isEmpty()) {
            log.info("Live site check: email, site address and photo storage are all set.");
        }
        missing.forEach(m -> log.warn("Live site check: {}", m));
    }

    /** What a live site still lacks. Kept apart from Spring so it can be tested as a plain sum. */
    static List<String> problems(AppProperties p, boolean smtp) {
        List<String> out = new ArrayList<>();
        boolean from = p.mail() != null && StringUtils.hasText(p.mail().from());
        if (!smtp || !from) {
            out.add("email is not set up (SPRING_MAIL_HOST and MAIL_FROM). Customers cannot receive their sign-in "
                    + "code, so nobody can sign in or order, and no order emails are sent.");
        }
        String site = p.siteUrl();
        if (!site.startsWith("https://") || site.contains("localhost")) {
            out.add("APP_PUBLIC_URL is '" + site + "'. Set it to the site's real https address; links in emails start with it.");
        }
        if (!p.secureCookies()) {
            out.add("the sign-in cookie is not limited to HTTPS (app.sessions.secure-cookie is false).");
        }
        AppProperties.Cloudinary c = p.cloudinary();
        boolean cloud = c != null && StringUtils.hasText(c.cloudName()) && StringUtils.hasText(c.apiKey()) && StringUtils.hasText(c.apiSecret());
        if (!cloud) {
            out.add("photos are kept in the folder '" + p.media().directory() + "' on this server. Keep that folder on a "
                    + "disk that survives a new release and back it up, or set the three CLOUDINARY values.");
        }
        return out;
    }
}
