package com.mdsbespoke.tailor.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Application-specific settings bound from the {@code app.*} namespace.
 * Validated at startup: the app refuses to boot with a missing or invalid value.
 */
@Validated
@ConfigurationProperties(prefix = "app")
public record AppProperties(@Valid @NotNull Cors cors) {

    /** Browser origins allowed to call the API, e.g. https://mdsbespoke.com. Never "*". */
    public record Cors(@NotEmpty List<@NotBlank String> allowedOrigins) {
    }
}
