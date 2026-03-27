package dev.iamkavindu.urlshortner.analytics;

import java.time.OffsetDateTime;

public record ClickEvent(long id, String shortCode, OffsetDateTime clickedAt, String referrer, String userAgent) {}
