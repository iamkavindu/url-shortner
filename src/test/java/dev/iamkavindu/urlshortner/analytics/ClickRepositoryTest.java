package dev.iamkavindu.urlshortner.analytics;

import static org.assertj.core.api.Assertions.assertThat;

import dev.iamkavindu.urlshortner.TestcontainersConfiguration;
import org.jooq.DSLContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jooq.test.autoconfigure.JooqTest;
import org.springframework.context.annotation.Import;

@JooqTest
@Import(TestcontainersConfiguration.class)
class ClickRepositoryTest {

    @Autowired
    private DSLContext dsl;

    private ClickRepository clickRepository;

    @BeforeEach
    void setUp() {
        clickRepository = new ClickRepository(dsl);
        // Create a url_mapping entry for FK-free click_event table
        // click_event has no FK to url_mapping, so we can insert directly
    }

    @Test
    void record_insertsClickEvent() {
        clickRepository.record("testcode", "https://google.com", "Mozilla/5.0");

        int count = clickRepository.countByShortCode("testcode");
        assertThat(count).isEqualTo(1);
    }

    @Test
    void findByShortCode_returnsRecordedEvents() {
        clickRepository.record("findcode", "https://ref.com", "Chrome/120");
        clickRepository.record("findcode", null, "Safari/17");

        var events = clickRepository.findByShortCode("findcode");

        assertThat(events).hasSize(2);
    }

    @Test
    void findByShortCode_returnsEmptyForUnknownCode() {
        var events = clickRepository.findByShortCode("unknown");

        assertThat(events).isEmpty();
    }

    @Test
    void countByShortCode_countsByCode() {
        clickRepository.record("countcode", null, null);
        clickRepository.record("countcode", null, null);
        clickRepository.record("othercode", null, null);

        assertThat(clickRepository.countByShortCode("countcode")).isEqualTo(2);
        assertThat(clickRepository.countByShortCode("othercode")).isEqualTo(1);
    }

    @Test
    void findByShortCode_returnsFieldsCorrectly() {
        clickRepository.record("fields", "https://ref.example.com", "TestAgent/1.0");

        var events = clickRepository.findByShortCode("fields");

        assertThat(events).hasSize(1);
        var event = events.getFirst();
        assertThat(event.shortCode()).isEqualTo("fields");
        assertThat(event.referrer()).isEqualTo("https://ref.example.com");
        assertThat(event.userAgent()).isEqualTo("TestAgent/1.0");
        assertThat(event.clickedAt()).isNotNull();
    }
}
