package io.github.peshke.launchio;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.View;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * A theme pack's "effects": "christmas": snow falling over Home, and strings of twinkling lights around the dock's
 * band and the top bar's buttons. One transparent view over everything, so only it redraws (about 30 times a
 * second); with reduced motion there is no snow and the lights stay lit.
 */
final class ChristmasView extends View {

    private static final int FLAKES = 70;
    private static final int[] COLORS = {0xFFFF453A, 0xFF30D158, 0xFFFFD60A, 0xFF0A84FF, 0xFFFF9F0A};
    private static final long FRAME_MS = 33, STILL_FRAME_MS = 500;

    private final boolean motion;
    private final float d;
    private final Random random = new Random();
    private final float[] fx = new float[FLAKES], fy = new float[FLAKES], fr = new float[FLAKES],
            fspeed = new float[FLAKES], fphase = new float[FLAKES];
    private final Paint flake = new Paint(Paint.ANTI_ALIAS_FLAG), bulb = new Paint(Paint.ANTI_ALIAS_FLAG),
            halo = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final List<View> lit = new ArrayList<>();
    /** Per lit view: its corner radius in dp (negative: a pill, half its height) and how far out the string runs. */
    private final List<float[]> litShape = new ArrayList<>();
    private View grid;
    private DockDecoration dock;
    private final RectF rect = new RectF();
    private final Path path = new Path();
    private final PathMeasure measure = new PathMeasure();
    private final float[] pos = new float[2];
    private final int[] here = new int[2], there = new int[2];
    private boolean running, seeded;
    private long last;
    private final Runnable frame = this::invalidate;

    ChristmasView(Context ctx, boolean motion) {
        super(ctx);
        this.motion = motion;
        d = ctx.getResources().getDisplayMetrics().density;
        flake.setColor(0xFFFFFFFF);
        setFocusable(false);
        setClickable(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    /** A pill-shaped view to string lights around (the top bar's buttons); skipped while it is not shown. */
    void light(View v) {
        light(v, -1, 6);
    }

    /** Lights around a view with these corners (dp; negative for a pill), this far outside it (dp). */
    void light(View v, float cornerDp, float outsetDp) {
        lit.add(v);
        litShape.add(new float[]{cornerDp, outsetDp});
    }

    /** The theme pack asks for it: "effects": "christmas" in its config.json. */
    static boolean wanted(Context ctx) {
        java.io.File dir = Config.dir(ctx);
        if (dir == null) return false;
        try {
            byte[] json = java.nio.file.Files.readAllBytes(new java.io.File(dir, Config.FILE_NAME).toPath());
            return "christmas".equals(new org.json.JSONObject(new String(json, java.nio.charset.StandardCharsets.UTF_8))
                    .optString("effects", ""));
        } catch (Exception e) {
            return false;   // no pack, or one Config already ignores
        }
    }

    /** Lights around the dock's band, which DockDecoration draws in the grid. */
    void lightDock(View grid, DockDecoration dock) {
        this.grid = grid;
        this.dock = dock;
    }

    void start() {
        running = true;
        last = SystemClock.uptimeMillis();
        invalidate();
    }

    void stop() {
        running = false;
        removeCallbacks(frame);
    }

    @Override
    protected void onDraw(Canvas c) {
        long now = SystemClock.uptimeMillis();
        float dt = Math.min(0.1f, (now - last) / 1000f);
        last = now;
        if (motion) snow(c, dt, now);
        getLocationInWindow(here);
        for (int k = 0; k < lit.size(); k++) {
            View v = lit.get(k);
            if (v.getVisibility() != VISIBLE || v.getWidth() == 0) continue;
            float[] shape = litShape.get(k);
            v.getLocationInWindow(there);
            float x = there[0] - here[0], y = there[1] - here[1];
            rect.set(x, y, x + v.getWidth(), y + v.getHeight());
            rect.inset(-shape[1] * d, -shape[1] * d);
            lights(c, rect, shape[0] < 0 ? rect.height() / 2 : shape[0] * d, 18 * d, now, 1 + k);
        }
        if (dock != null && grid != null && dock.bandShown()) {
            grid.getLocationInWindow(there);
            rect.set(dock.band());
            rect.offset(there[0] - here[0], there[1] - here[1]);
            rect.inset(-5 * d, -5 * d);
            lights(c, rect, dock.bandRadius() + 5 * d, 26 * d, now, 2);
        }
        if (running) postDelayed(frame, motion ? FRAME_MS : STILL_FRAME_MS);
    }

    private void snow(Canvas c, float dt, long now) {
        int w = getWidth(), h = getHeight();
        if (w == 0 || h == 0) return;
        if (!seeded) {
            for (int i = 0; i < FLAKES; i++) newFlake(i, w, random.nextFloat() * h);
            seeded = true;
        }
        for (int i = 0; i < FLAKES; i++) {
            fy[i] += fspeed[i] * dt;
            fx[i] += (float) Math.sin(now / 1400.0 + fphase[i]) * 14 * d * dt;
            if (fy[i] - fr[i] > h) newFlake(i, w, -fr[i]);
            flake.setAlpha((int) (110 + fr[i] / d * 30));   // bigger flakes are nearer, so brighter
            c.drawCircle(fx[i], fy[i], fr[i], flake);
        }
    }

    /** A colour index that looks random but is the same for a bulb all through one twinkle. */
    static int colorAt(int string, int bulb, long turn) {
        long h = (string * 0x9E3779B97F4A7C15L) ^ (bulb * 0xC2B2AE3D27D4EB4FL) ^ (turn * 0x165667B19E3779F9L);
        h ^= h >>> 33;
        h *= 0xFF51AFD7ED558CCDL;
        h ^= h >>> 33;
        return (int) Math.floorMod(h, (long) COLORS.length);
    }

    private void newFlake(int i, int w, float y) {
        fx[i] = random.nextFloat() * w;
        fy[i] = y;
        fr[i] = (1.2f + random.nextFloat() * 2.8f) * d;
        fspeed[i] = (18 + random.nextFloat() * 40) * d * (fr[i] / (3 * d));
        fphase[i] = random.nextFloat() * 6.28f;
    }

    /**
     * Bulbs evenly along a rounded outline, twinkling out of step. Each takes a new colour at random from COLORS
     * every time it fades to its darkest, so the change never shows as a jump.
     */
    private void lights(Canvas c, RectF r, float radius, float spacing, long now, int string) {
        path.reset();
        path.addRoundRect(r, radius, radius, Path.Direction.CW);
        measure.setPath(path, true);
        float length = measure.getLength();
        int n = Math.max(4, Math.round(length / spacing));
        for (int i = 0; i < n; i++) {
            measure.getPosTan(i * length / n, pos, null);
            double x = now / 520.0 + i * 1.9;
            float glow = motion ? 0.55f + 0.45f * (float) Math.sin(x) : 1f;
            long turn = motion ? (long) Math.floor((x - 1.5 * Math.PI) / (2 * Math.PI)) : 0;   // + 1 at each darkest point
            int color = COLORS[colorAt(string, i, turn)];
            halo.setColor(color);
            halo.setAlpha((int) (70 * glow));
            c.drawCircle(pos[0], pos[1], 6.5f * d, halo);
            bulb.setColor(color);
            bulb.setAlpha((int) (255 * (0.5f + 0.5f * glow)));
            c.drawCircle(pos[0], pos[1], 2.8f * d, bulb);
        }
    }
}
