package com.intelliassist.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import org.junit.jupiter.api.Test;

class VectorUtilsTest {

    @Test
    void cosineSimilarity_identicalVectors_isOne() {
        float[] v = {1f, 2f, 3f};
        assertThat(VectorUtils.cosineSimilarity(v, v)).isCloseTo(1.0, within(1e-6));
    }

    @Test
    void cosineSimilarity_orthogonalVectors_isZero() {
        assertThat(VectorUtils.cosineSimilarity(new float[]{1f, 0f}, new float[]{0f, 1f})).isCloseTo(0.0, within(1e-6));
    }

    @Test
    void cosineSimilarity_differentDimensions_throws() {
        assertThatThrownBy(() -> VectorUtils.cosineSimilarity(new float[]{1f}, new float[]{1f, 2f}))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void normalize_producesUnitLength() {
        float[] n = VectorUtils.normalize(new float[]{3f, 4f});
        assertThat(n[0]).isCloseTo(0.6f, within(1e-6f));
        assertThat(n[1]).isCloseTo(0.8f, within(1e-6f));
    }

    @Test
    void bytesRoundTrip_preservesValues() {
        float[] original = {0.1f, -2.5f, 3.75f, 0f};
        assertThat(VectorUtils.fromBytes(VectorUtils.toBytes(original))).containsExactly(original);
    }
}
