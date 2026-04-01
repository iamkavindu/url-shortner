package dev.iamkavindu.urlshortner.shorturl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class Base62Test {

    @Test
    void encode_singleDigitIsPaddedToLength() {
        assertThat(Base62.encode(1, 7)).isEqualTo("0000001");
    }

    @Test
    void encode_multiDigitValueIsPaddedToLength() {
        // Base62(62) = "10" → padded to "0000010"
        assertThat(Base62.encode(62, 7)).isEqualTo("0000010");
    }

    @Test
    void encode_largeNumberFitsInLength() {
        assertThat(Base62.encode(1_000_000L, 7)).hasSize(7);
    }

    @Test
    void encode_zeroThrows() {
        assertThatThrownBy(() -> Base62.encode(0, 7)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void encode_negativeThrows() {
        assertThatThrownBy(() -> Base62.encode(-1, 7)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void encode_producesUniqueValues() {
        assertThat(Base62.encode(1, 7)).isNotEqualTo(Base62.encode(2, 7));
    }

    @Test
    void encode_noLeadingZerosWhenCodeFillsLength() {
        // 62^6 = 56_800_235_584 — smallest ID whose raw encoding is exactly 7 chars
        assertThat(Base62.encode(56_800_235_584L, 7)).hasSize(7).doesNotStartWith("0");
    }

    @Test
    void encode_alwaysSevenCharsForSmallIds() {
        for (long id = 1; id <= 100; id++) {
            assertThat(Base62.encode(id, 7)).hasSize(7);
        }
    }

    @Test
    void encode_throwsWhenEncodedValueExceedsLength() {
        // 62^7 encodes to 8 chars — must be rejected
        assertThatThrownBy(() -> Base62.encode(3_521_614_606_208L, 7)).isInstanceOf(IllegalArgumentException.class);
    }
}
