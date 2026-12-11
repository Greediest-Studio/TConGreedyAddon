package com.smd.tcongreedyaddon.client.render.material;

final class CyclicColourGradient {

    private static final double TWO_PI = Math.PI * 2.0D;

    private CyclicColourGradient() {
    }

    /** Samples colours whose centres are evenly spaced around a circle. */
    static int sample(int[] colours, double angle) {
        if (colours.length == 1) {
            return colours[0];
        }

        double normalizedAngle = angle % TWO_PI;
        if (normalizedAngle < 0.0D) {
            normalizedAngle += TWO_PI;
        }

        double colourPosition = normalizedAngle * colours.length / TWO_PI - 0.5D;
        int lowerPosition = (int) Math.floor(colourPosition);
        double blend = colourPosition - lowerPosition;
        int lowerIndex = Math.floorMod(lowerPosition, colours.length);
        int upperIndex = (lowerIndex + 1) % colours.length;
        return interpolate(colours[lowerIndex], colours[upperIndex], blend);
    }

    private static int interpolate(int first, int second, double blend) {
        int alpha = interpolateChannel(first >>> 24, second >>> 24, blend);
        int red = interpolateChannel(first >>> 16, second >>> 16, blend);
        int green = interpolateChannel(first >>> 8, second >>> 8, blend);
        int blue = interpolateChannel(first, second, blend);
        return alpha << 24 | red << 16 | green << 8 | blue;
    }

    private static int interpolateChannel(int first, int second, double blend) {
        return (int) Math.round((first & 0xFF) + ((second & 0xFF) - (first & 0xFF)) * blend);
    }
}
