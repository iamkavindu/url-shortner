package dev.iamkavindu.urlshortner.shorturl;

class Base62 {

    private static final String ALPHABET = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";
    private static final int BASE = ALPHABET.length();

    static final int CODE_LENGTH = 7;

    private Base62() {}

    static String encode(long n, int length) {
        if (n <= 0) throw new IllegalArgumentException("n must be positive");
        StringBuilder sb = new StringBuilder();
        while (n > 0) {
            sb.append(ALPHABET.charAt((int) (n % BASE)));
            n /= BASE;
        }
        String code = sb.reverse().toString();
        if (code.length() > length) {
            throw new IllegalArgumentException("Encoded value '%s' exceeds required length %d".formatted(code, length));
        }
        return "0".repeat(length - code.length()) + code;
    }
}
