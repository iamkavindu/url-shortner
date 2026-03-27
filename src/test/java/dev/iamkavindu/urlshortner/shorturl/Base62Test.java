package dev.iamkavindu.urlshortner.shorturl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class Base62Test {

    @Test
    void encode_singleDigit() {
        assertThat(Base62.encode(1)).isEqualTo("1");
    }

    @Test
    void encode_multipleDigits() {
        assertThat(Base62.encode(62)).isEqualTo("10");
    }

    @Test
    void encode_largeNumber() {
        String encoded = Base62.encode(1_000_000L);
        assertThat(encoded).isNotBlank();
        assertThat(encoded.length()).isLessThanOrEqualTo(4);
    }

    @Test
    void encode_zeroThrows() {
        assertThatThrownBy(() -> Base62.encode(0)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void encode_negativeThrows() {
        assertThatThrownBy(() -> Base62.encode(-1)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void encode_producesUniqueValues() {
        assertThat(Base62.encode(1)).isNotEqualTo(Base62.encode(2));
    }
}
