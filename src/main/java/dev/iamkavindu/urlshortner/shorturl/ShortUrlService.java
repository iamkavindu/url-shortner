package dev.iamkavindu.urlshortner.shorturl;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ShortUrlService {

    private final ShortUrlRepository shortUrlRepository;

    ShortUrlService(ShortUrlRepository shortUrlRepository) {
        this.shortUrlRepository = shortUrlRepository;
    }

    public Optional<ShortUrl> findByShortCode(String shortCode) {
        return shortUrlRepository.findByShortCode(shortCode);
    }

    public List<ShortUrl> findByOwner(UUID ownerId) {
        return shortUrlRepository.findByOwner(ownerId);
    }

    @Transactional
    public ShortUrl shorten(String originalUrl, LocalDate expiresAt, UUID ownerId) {
        return shortUrlRepository.create(originalUrl, ownerId, expiresAt);
    }

    @Transactional
    public void delete(long id) {
        shortUrlRepository.deleteById(id);
    }

    @Transactional
    public void expireNow(long id) {
        shortUrlRepository.expireById(id);
    }
}
