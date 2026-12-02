package local.gxr.ambient;

import java.util.Arrays;

public final class GlowPixelsTest {
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        int size = GlowPixels.SIZE;
        int mid = size / 2;
        int[] frame = new int[size * size];
        int[] glow = new int[frame.length];
        GlowPixels.Tuning defaults = new GlowPixels.Tuning(28, 32, 56, 4, 63);
        for (int y = 0; y < size; y++) {
            Arrays.fill(frame, y * size, y * size + mid, 0xff0000ff);
            Arrays.fill(frame, y * size + mid, (y + 1) * size, 0xffff7000);
        }
        GlowPixels.render(frame, size, size, 1.6f, defaults, glow);
        int left = glow[mid * size + 4], right = glow[mid * size + size - 5];
        check(left >>> 24 > 0 && (left & 0xffffff) == 0x0000ff, "left glow follows blue side");
        check(right >>> 24 > 0 && (right & 0xffffff) == 0xff7000, "right glow follows orange side");
        check(glow[mid * size + 2] >>> 24 < left >>> 24, "glow fades outward");
        check(glow[mid * size] == 0, "outside edge is transparent");
        check(glow[mid * size + mid] == 0, "center of window stays transparent");
        Arrays.fill(frame, 0xff001224);
        GlowPixels.render(frame, size, size, 1.6f, defaults, glow);
        int dim = glow[mid * size + 4];
        check(dim >>> 24 == left >>> 24, "dim scene has enough opacity to be visible");
        check((dim & 0xffff) == 0x2448, "lifted blue retains the source hue");
        GlowPixels.Tuning dark = new GlowPixels.Tuning(40, 40, 0, 36, 100);
        GlowPixels.render(frame, size, size, 1.6f, dark, glow);
        check(Arrays.stream(glow).allMatch(pixel -> pixel >>> 24 == 0), "live cutoff can suppress that scene");
        Arrays.fill(frame, 0xff030404);
        GlowPixels.render(frame, size, size, 1.6f, defaults, glow);
        check(Arrays.stream(glow).allMatch(pixel -> pixel >>> 24 == 0), "near-black noise adds no visible tint");
        Arrays.fill(frame, 0xff000000);
        GlowPixels.render(frame, size, size, 0.65f, defaults, glow);
        check(Arrays.stream(glow).noneMatch(pixel -> pixel != 0), "black media casts no glow");
        int[] old = {0xff0000ff}, next = {0xffff0000};
        GlowPixels.smooth(old, next, 63);
        check((next[0] & 0xff) > 0 && ((next[0] >>> 16) & 0xff) > 0, "color changes blend across frames");
        next[0] = 0xffff0000;
        GlowPixels.smooth(old, next, 100);
        check(next[0] == 0xffff0000, "full response skips smoothing");
    }
}
