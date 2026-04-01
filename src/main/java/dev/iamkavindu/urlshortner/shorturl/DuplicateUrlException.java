package dev.iamkavindu.urlshortner.shorturl;

public class DuplicateUrlException extends RuntimeException {

    DuplicateUrlException(String originalUrl) {
        super("An active short URL already exists for: " + originalUrl);
    }
}
