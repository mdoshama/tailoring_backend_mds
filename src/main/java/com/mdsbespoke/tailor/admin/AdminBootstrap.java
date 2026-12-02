package com.mdsbespoke.tailor.admin;

import com.mdsbespoke.tailor.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Creates the first staff account from ADMIN_EMAIL / ADMIN_PASSWORD, only when no account exists yet.
 * There is no public sign-up. After the first start, remove ADMIN_PASSWORD from the environment.
 */
@Component
class AdminBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);
    private static final int MIN_PASSWORD_LENGTH = 12;

    private final AdminUserRepository users;
    private final PasswordEncoder encoder;
    private final AppProperties properties;

    AdminBootstrap(AdminUserRepository users, PasswordEncoder encoder, AppProperties properties) {
        this.users = users;
        this.encoder = encoder;
        this.properties = properties;
    }

    @Override
    public void run(ApplicationArguments args) {
        AppProperties.Admin admin = properties.admin();
        if (admin == null || isBlank(admin.bootstrapEmail()) || isBlank(admin.bootstrapPassword())) {
            if (users.count() == 0) {
                log.warn("No admin account exists. Set ADMIN_EMAIL and ADMIN_PASSWORD to create the first one.");
            }
            return;
        }
        if (users.count() > 0) {
            return;
        }
        if (admin.bootstrapPassword().length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalStateException("ADMIN_PASSWORD must be at least " + MIN_PASSWORD_LENGTH + " characters.");
        }
        users.save(new AdminUser(admin.bootstrapEmail().trim(), encoder.encode(admin.bootstrapPassword()),
                "Administrator", StaffRole.ADMIN));
        log.info("Created the first admin account for {}", admin.bootstrapEmail().trim());
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
