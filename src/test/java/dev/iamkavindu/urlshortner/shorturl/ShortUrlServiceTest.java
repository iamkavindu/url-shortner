package dev.iamkavindu.urlshortner.shorturl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ShortUrlServiceTest {

    @Mock
    private ShortUrlRepository shortUrlRepository;

    private ShortUrlService service;

    @BeforeEach
    void setUp() {
        service = new ShortUrlService(shortUrlRepository);
    }

    @Test
    void shorten_delegatesToRepository() {
        UUID ownerId = UUID.randomUUID();
        LocalDate expiresAt = LocalDate.now().plusDays(30);
        ShortUrl expected = new ShortUrl(1L, "1", "https://example.com", OffsetDateTime.now(), expiresAt, 0, "ACTIVE");
        when(shortUrlRepository.create("https://example.com", ownerId, expiresAt))
                .thenReturn(expected);

        ShortUrl result = service.shorten("https://example.com", expiresAt, ownerId);

        assertThat(result).isEqualTo(expected);
        verify(shortUrlRepository).create("https://example.com", ownerId, expiresAt);
    }

    @Test
    void findByOwner_delegatesToRepository() {
        UUID ownerId = UUID.randomUUID();
        when(shortUrlRepository.findByOwner(ownerId)).thenReturn(List.of());

        List<ShortUrl> result = service.findByOwner(ownerId);

        assertThat(result).isEmpty();
        verify(shortUrlRepository).findByOwner(ownerId);
    }

    @Test
    void findByShortCode_delegatesToRepository() {
        ShortUrl expected = new ShortUrl(1L, "abc", "https://example.com", OffsetDateTime.now(), null, 5, "ACTIVE");
        when(shortUrlRepository.findByShortCode("abc")).thenReturn(Optional.of(expected));

        Optional<ShortUrl> result = service.findByShortCode("abc");

        assertThat(result).contains(expected);
    }

    @Test
    void delete_delegatesToRepository() {
        service.delete(42L);

        verify(shortUrlRepository).deleteById(42L);
    }

    @Test
    void expireNow_delegatesToRepository() {
        service.expireNow(42L);

        verify(shortUrlRepository).expireById(42L);
    }
}
