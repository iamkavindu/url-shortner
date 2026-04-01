package dev.iamkavindu.urlshortner.shorturl;

public class ShortCodeCollisionException extends RuntimeException {

    ShortCodeCollisionException(String url, int attempts, Throwable cause) {
        super("Failed to generate a unique short code for URL after %d attempts: %s".formatted(attempts, url), cause);
    }
}
