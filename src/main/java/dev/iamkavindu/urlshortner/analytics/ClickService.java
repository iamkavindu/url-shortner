package dev.iamkavindu.urlshortner.analytics;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ClickService {

    private final ClickRepository clickRepository;

    ClickService(ClickRepository clickRepository) {
        this.clickRepository = clickRepository;
    }

    @Transactional
    public void record(String shortCode, String referrer, String userAgent) {
        clickRepository.record(shortCode, referrer, userAgent);
    }

    public List<ClickEvent> findEventsForShortCode(String shortCode) {
        return clickRepository.findByShortCode(shortCode);
    }

    public int getTotalClicks(String shortCode) {
        return clickRepository.countByShortCode(shortCode);
    }
}
