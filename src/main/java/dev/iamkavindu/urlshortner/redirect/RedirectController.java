package dev.iamkavindu.urlshortner.redirect;

import dev.iamkavindu.urlshortner.analytics.ClickService;
import dev.iamkavindu.urlshortner.shorturl.ShortUrlService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@Controller
public class RedirectController {

    private static final String SHORT_CODE_PATTERN = "(?!login$|analytics|my-links$|error$)[0-9A-Za-z]{1,11}";

    private final ShortUrlService shortUrlService;
    private final ClickService clickService;

    RedirectController(ShortUrlService shortUrlService, ClickService clickService) {
        this.shortUrlService = shortUrlService;
        this.clickService = clickService;
    }

    @GetMapping("/{code:" + SHORT_CODE_PATTERN + "}")
    public void redirect(@PathVariable String code, HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        var result = shortUrlService.findByShortCode(code);
        if (result.isEmpty() || !result.get().isActive()) {
            response.sendError(HttpStatus.NOT_FOUND.value());
            return;
        }
        String referrer = request.getHeader("Referer");
        String userAgent = request.getHeader("User-Agent");
        clickService.record(code, referrer, userAgent);
        response.sendRedirect(result.get().originalUrl());
    }
}
