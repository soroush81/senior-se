package com.ega.platform;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Application settings bound from {@code ega.*}. Secrets never live here; they come from the environment.
 *
 * @param defaultTimezone IANA zone used for new users until they choose one (owner: Europe/Amsterdam)
 * @param aiProvider      runtime LLM provider; {@code none} = no LLM calls from the app (ADR-0009)
 * @param publicBaseUrl   absolute base URL used in links sent outside the app (Telegram)
 */
@Validated
@ConfigurationProperties(prefix = "ega")
public record EgaProperties(
        @NotBlank String defaultTimezone,
        @NotBlank String aiProvider,
        @NotBlank String publicBaseUrl) {
}
