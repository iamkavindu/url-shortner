package dev.iamkavindu.urlshortner.shorturl;

import java.time.LocalDate;
import java.util.UUID;

public record ShortUrl(
        UUID id,
        String shortCode,
        String originalUrl,
        LocalDate createdAt,
        LocalDate expiresAt,
        int clickCount,
        String status) {}
