package com.smd.tcongreedyaddon.client.render.material;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CyclicColourGradientTest {

    private static final int[] COLOURS = {
            0xFFFF0000,
            0xFF00FF00,
            0xFF00FFFF,
            0xFF0000FF
    };

    @Test
    void placesColoursAtSectorCentresCounterClockwiseFromUpperRight() {
        assertEquals(COLOURS[0], CyclicColourGradient.sample(COLOURS, Math.PI / 4.0D));
        assertEquals(COLOURS[1], CyclicColourGradient.sample(COLOURS, Math.PI * 3.0D / 4.0D));
        assertEquals(COLOURS[2], CyclicColourGradient.sample(COLOURS, Math.PI * 5.0D / 4.0D));
        assertEquals(COLOURS[3], CyclicColourGradient.sample(COLOURS, Math.PI * 7.0D / 4.0D));
    }

    @Test
    void blendsEvenlyAcrossTheUpperRightOrigin() {
        assertEquals(0xFF800080, CyclicColourGradient.sample(COLOURS, 0.0D));
        assertEquals(0xFF800080, CyclicColourGradient.sample(COLOURS, Math.PI * 2.0D));
    }

    @Test
    void returnsTheOnlyColourWithoutInterpolation() {
        assertEquals(0x12345678, CyclicColourGradient.sample(new int[] { 0x12345678 }, 1.234D));
    }
}
