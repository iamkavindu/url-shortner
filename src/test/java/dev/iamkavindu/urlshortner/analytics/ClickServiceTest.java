package dev.iamkavindu.urlshortner.analytics;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ClickServiceTest {

    @Mock
    private ClickRepository clickRepository;

    private ClickService service;

    @BeforeEach
    void setUp() {
        service = new ClickService(clickRepository);
    }

    @Test
    void record_delegatesToRepository() {
        service.record("abc12", "https://google.com", "Mozilla/5.0");

        verify(clickRepository).record("abc12", "https://google.com", "Mozilla/5.0");
    }

    @Test
    void findEventsForShortCode_delegatesToRepository() {
        when(clickRepository.findByShortCode("abc12")).thenReturn(List.of());

        var result = service.findEventsForShortCode("abc12");

        assertThat(result).isEmpty();
        verify(clickRepository).findByShortCode("abc12");
    }

    @Test
    void getTotalClicks_delegatesToRepository() {
        when(clickRepository.countByShortCode("abc12")).thenReturn(42);

        int result = service.getTotalClicks("abc12");

        assertThat(result).isEqualTo(42);
        verify(clickRepository).countByShortCode("abc12");
    }
}
