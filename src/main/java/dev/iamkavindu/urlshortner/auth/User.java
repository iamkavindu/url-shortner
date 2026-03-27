package dev.iamkavindu.urlshortner.auth;

import java.io.Serial;
import java.io.Serializable;
import java.util.UUID;

public record User(UUID id, String email) implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;
}
