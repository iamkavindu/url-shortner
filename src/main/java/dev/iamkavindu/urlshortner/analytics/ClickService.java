package dev.iamkavindu.urlshortner.analytics;

import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class ClickService {
    public List<ClickEvent> findEventsForShortCode(String shortCode) {
        return new ArrayList<>();
    }

    public int getTotalClicks(String shortCode) {
        return 0;
    }
}
