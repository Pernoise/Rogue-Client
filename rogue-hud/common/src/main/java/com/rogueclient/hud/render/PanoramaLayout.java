package com.rogueclient.hud.render;

/**
 * Pure maths for the title-screen background: two flat 16:9 images shown one after the other with a slow
 * pan/zoom ("Ken Burns") and a dip through the launcher's ebony black between them. No Minecraft classes here.
 */
public final class PanoramaLayout {
    private PanoramaLayout() {}

    public static final int TEX_W = 1920, TEX_H = 1080, IMAGES = 2;
    private static final long HOLD_MS = 16_000, FADE_MS = 1_800, PERIOD = HOLD_MS + 2 * FADE_MS;
    private static final double ZOOM = 1.07;

    /** Which image, the source region to sample (cover-fit, zoomed and panned) and how dark the dip overlay is (0..1). */
    public static final class Frame {
        private final int image, regionW, regionH;
        private final float u, v, darkness;
        Frame(int image, float u, float v, int regionW, int regionH, float darkness) {
            this.image = image; this.u = u; this.v = v; this.regionW = regionW; this.regionH = regionH; this.darkness = darkness;
        }
        public int image() { return image; }
        public float u() { return u; }
        public float v() { return v; }
        public int regionW() { return regionW; }
        public int regionH() { return regionH; }
        public float darkness() { return darkness; }
    }

    public static Frame at(long timeMs, int screenW, int screenH) {
        long t = Math.max(0, timeMs);
        int image = (int) ((t / PERIOD) % IMAGES);
        long in = t % PERIOD;
        float dark;
        if (in < FADE_MS) dark = 1f - in / (float) FADE_MS;                       // fade in from dark
        else if (in > PERIOD - FADE_MS) dark = (in - (PERIOD - FADE_MS)) / (float) FADE_MS; // fade out to dark
        else dark = 0f;

        // Cover-fit: the visible region has the screen's aspect ratio and fills the screen completely.
        double screenAspect = screenW / (double) Math.max(1, screenH), texAspect = TEX_W / (double) TEX_H;
        double rw, rh;
        if (screenAspect >= texAspect) { rw = TEX_W; rh = TEX_W / screenAspect; } else { rh = TEX_H; rw = TEX_H * screenAspect; }
        rw /= ZOOM; rh /= ZOOM;
        int w = (int) Math.max(1, Math.min(TEX_W, Math.round(rw))), h = (int) Math.max(1, Math.min(TEX_H, Math.round(rh)));

        // Slow drift inside the zoom margin, one gentle cycle every ~70 s, different phase per image.
        double ph = 2 * Math.PI * (t / 70_000.0) + image * 1.7;
        float u = (float) ((TEX_W - w) * (0.5 + 0.5 * Math.sin(ph)));
        float v = (float) ((TEX_H - h) * (0.5 + 0.5 * Math.sin(ph * 0.63 + 1.0)));
        return new Frame(image, u, v, w, h, dark);
    }
}
