package dev.iamkavindu.urlshortner.shorturl;

import java.time.LocalDate;
import java.time.OffsetDateTime;

public record ShortUrl(
        long id,
        String shortCode,
        String originalUrl,
        OffsetDateTime createdAt,
        LocalDate expiresAt,
        long clickCount,
        String status) {

    public boolean isActive() {
        return "ACTIVE".equals(status) && (expiresAt == null || !LocalDate.now().isAfter(expiresAt));
    }
}
