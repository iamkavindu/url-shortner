package dev.iamkavindu.urlshortner.shorturl;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class ShortUrlService {

    public List<ShortUrl> findByOwner(UUID ownerId) {
        return new ArrayList<>();
    }

    public ShortUrl shorten(String originalUrl, LocalDate expiresAt, UUID ownerId) {
        return new ShortUrl(UUID.randomUUID(), "abc12", originalUrl, LocalDate.now(), expiresAt, 0, "ACTIVE");
    }

    public void delete(UUID id) {}

    public void expireNow(UUID id) {}
}
