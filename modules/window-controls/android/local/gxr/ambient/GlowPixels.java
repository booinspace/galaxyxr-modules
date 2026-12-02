package local.gxr.ambient;

/** Maps frame colors onto a soft border with a transparent opening for the window. */
final class GlowPixels {
    static final int SIZE = 48;
    static final class Tuning {
        final float strength, reach, lift;
        final int cutoff, response;

        Tuning(int strength, int reach, int lift, int cutoff, int response) {
            this.strength = 255f * strength / 100;
            this.reach = reach / 100f;
            this.lift = 255f * lift / 100;
            this.cutoff = cutoff;
            this.response = response;
        }
    }

    private GlowPixels() {}

    static void render(int[] frame, int width, int height, float aspect, Tuning settings, int[] output) {
        float windowWidth = 1 / (1 + 2 * settings.reach * Math.min(1, 1 / aspect));
        float windowHeight = 1 / (1 + 2 * settings.reach * Math.min(1, aspect));
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                float u = ((x + 0.5f) / SIZE - 0.5f) * 2;
                float v = ((y + 0.5f) / SIZE - 0.5f) * 2;
                float dx = Math.max(0, (Math.abs(u) - windowWidth) / (1 - windowWidth));
                float dy = Math.max(0, (Math.abs(v) - windowHeight) / (1 - windowHeight));
                float distance = (float) Math.sqrt(dx * dx + dy * dy);
                if (dx + dy == 0 || distance >= 1 || x == 0 || y == 0 || x == SIZE - 1 || y == SIZE - 1) {
                    output[y * SIZE + x] = 0;
                    continue;
                }
                // Sample inside the frame to reduce the influence of thin black bars and app chrome.
                int sx = Math.round((0.5f + 0.34f * clamp(u / windowWidth)) * (width - 1));
                int sy = Math.round((0.5f + 0.30f * clamp(v / windowHeight)) * (height - 1));
                int red = 0, green = 0, blue = 0, weight = 0;
                for (int iy = Math.max(0, sy - 2); iy <= Math.min(height - 1, sy + 2); iy++) {
                    for (int ix = Math.max(0, sx - 2); ix <= Math.min(width - 1, sx + 2); ix++) {
                        int rgb = frame[iy * width + ix];
                        int r = (rgb >>> 16) & 255, g = (rgb >>> 8) & 255, b = rgb & 255;
                        int sampleWeight = Math.max(r, Math.max(g, b));
                        red += r * sampleWeight;
                        green += g * sampleWeight;
                        blue += b * sampleWeight;
                        weight += sampleWeight;
                    }
                }
                if (weight == 0) {
                    output[y * SIZE + x] = 0;
                    continue;
                }
                int r = red / weight, g = green / weight, b = blue / weight;
                int peak = Math.max(r, Math.max(g, b));
                // Lift dim colors without shifting their hue or amplifying near-black video noise.
                float strength = Math.max(0, Math.min(1, (peak - settings.cutoff) / 32f));
                float gain = Math.max(1, (float) Math.sqrt(settings.lift / Math.max(1, peak)));
                r = Math.round(r * gain);
                g = Math.round(g * gain);
                b = Math.round(b * gain);
                float falloff = 1 - distance;
                int alpha = Math.round(settings.strength * falloff * falloff * strength);
                output[y * SIZE + x] = (alpha << 24) | (r << 16) | (g << 8) | b;
            }
        }
    }

    static void smooth(int[] previous, int[] next, int response) {
        for (int i = 0; i < next.length; i++) {
            int a = previous[i], b = next[i], result = 0;
            for (int shift = 0; shift <= 24; shift += 8) {
                int after = (b >>> shift) & 255;
                int before = (a >>> shift) & 255;
                int value = (before * (100 - response) + after * response + 50) / 100;
                if (value == before) value += Integer.compare(after, before);
                result |= value << shift;
            }
            next[i] = result;
        }
    }

    private static float clamp(float value) { return Math.max(-1, Math.min(1, value)); }
}
