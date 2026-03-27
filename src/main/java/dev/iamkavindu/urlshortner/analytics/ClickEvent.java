package dev.iamkavindu.urlshortner.analytics;

import java.time.LocalDateTime;
import java.util.UUID;

public record ClickEvent(UUID id, String shortCode, LocalDateTime timestamp, String referrer, String userAgent) {}
