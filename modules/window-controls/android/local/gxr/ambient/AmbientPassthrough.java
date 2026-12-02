package local.gxr.ambient;

import android.app.ActivityManager.RunningTaskInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.hardware.HardwareBuffer;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.SystemClock;
import android.util.Log;
import android.util.SparseArray;
import android.view.SurfaceControl;
import java.lang.reflect.Field;

/** Samples the focused 2D task and draws an input-transparent color spill in its scene graph. */
public final class AmbientPassthrough {
    private static final int SAMPLE_SIZE = 48;
    private static final int INTERVAL_MS = 200;
    private final Object repository, observer, lock;
    private final SparseArray<?> tasks;
    private final Class<?> cpm, nodeType, updatesType, graphicBuffer, screenCapture, layerBuilder, layerArgs;
    private final float pixelsPerMeter;
    private final HandlerThread thread = new HandlerThread("gxr-ambient-passthrough");
    private final Handler worker;
    private final int[] frame = new int[SAMPLE_SIZE * SAMPLE_SIZE];
    private final int[] glow = new int[GlowPixels.SIZE * GlowPixels.SIZE];
    private final int[] previous = new int[glow.length];
    private final Paint replace = new Paint();
    private Bitmap texture;
    private SurfaceControl glowLayer;
    private Object node, parent, lastWindow;
    private boolean hasPrevious, failed;
    private int previousWidth, previousHeight;
    private float previousReach;
    private volatile boolean closing, stopped;
    private volatile long leaseUntil;
    private volatile GlowPixels.Tuning tuning = new GlowPixels.Tuning(28, 32, 56, 4, 63);

    public AmbientPassthrough(Object repository, Object observer, Object organizer) throws Exception {
        this.repository = repository;
        this.observer = observer;
        lock = field(organizer, "mLock");
        tasks = (SparseArray<?>) field(organizer, "mTasks");
        cpm = Class.forName("android.graphics.CPM");
        nodeType = Class.forName("android.graphics.CPM$Node");
        updatesType = Class.forName("android.graphics.CPM$NodeUpdates");
        graphicBuffer = Class.forName("android.graphics.GraphicBuffer");
        screenCapture = Class.forName("android.window.ScreenCapture");
        layerBuilder = Class.forName("android.window.ScreenCapture$LayerCaptureArgs$Builder");
        layerArgs = Class.forName("android.window.ScreenCapture$LayerCaptureArgs");
        Class<?> metrics = repository.getClass().getClassLoader().loadClass("com.android.systemui.xr.ui.DisplayMetrics");
        Object displayMetrics = metrics.getField("INSTANCE").get(null);
        pixelsPerMeter = ((Number) call(displayMetrics, "getPixelsPerMeter")).floatValue();
        if (!Float.isFinite(pixelsPerMeter) || pixelsPerMeter <= 0) throw new IllegalStateException("Invalid XR scale");
        replace.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC));
        thread.start();
        worker = new Handler(thread.getLooper());
        worker.post(this::tick);
    }

    /** Renew from the existing Window Controls supervisor. */
    public void pulse(boolean enabled, int strength, int reach, int lift, int cutoff, int response) {
        tuning = new GlowPixels.Tuning(strength, reach, lift, cutoff, response);
        leaseUntil = enabled ? SystemClock.uptimeMillis() + 1500 : 0;
    }
    public void close() { closing = true; }
    public boolean isStopped() { return stopped; }

    private boolean active() throws Exception {
        if (closing || SystemClock.uptimeMillis() >= leaseUntil) return false;
        Object pt = value(observer, "getCurrentPassthroughModeState");
        return pt != null && pt.getClass().getSimpleName().equals("Home") &&
                Boolean.TRUE.equals(call(pt, "getEnabled")) &&
                ((Number) call(pt, "getComputedAlpha")).floatValue() > 0 &&
                value(observer, "getCurrentlyRenderingOpenXrTaskId") == null &&
                Boolean.FALSE.equals(value(observer, "isFadeOverlayVisible")) &&
                String.valueOf(cpm.getMethod("getPassthroughCameraState").invoke(null))
                        .equals("PASSTHROUGH_CAMERA_STATE_STARTED");
    }

    private Target target() throws Exception {
        synchronized (lock) {
            Target found = null;
            Target preview = null;
            boolean settingsFocused = false;
            for (int i = 0; i < tasks.size(); i++) {
                Object entry = tasks.valueAt(i);
                RunningTaskInfo info = (RunningTaskInfo) call(entry, "getTaskInfo");
                if (!Boolean.TRUE.equals(field(info, "isVisible")) ||
                        !Boolean.TRUE.equals(field(info, "isVisibleRequested")) || ((Integer) field(info, "userId")) != 0 ||
                        info.baseActivity == null) continue;
                String pkg = info.baseActivity.getPackageName();
                boolean focused = Boolean.TRUE.equals(field(info, "isFocused"));
                if (pkg.equals("me.weishu.kernelsu")) {
                    settingsFocused |= focused && info.topActivity != null &&
                            info.topActivity.getClassName().equals("me.weishu.kernelsu.ui.webui.WebUIActivity");
                    continue;
                }
                if (pkg.equals("com.android.systemui") || pkg.equals("com.samsung.android.app.xr.home") ||
                        (!focused && lastWindow == null)) continue;
                Target candidate = targetFor(entry, info);
                if (candidate == null) continue;
                if (!focused) {
                    if (candidate.window.equals(lastWindow)) preview = candidate;
                    continue;
                }
                if (found != null) return null;
                found = candidate;
            }
            if (found != null) return found;
            return settingsFocused ? preview : null;
        }
    }

    private Target targetFor(Object entry, RunningTaskInfo info) throws Exception {
        Object metadata = call(repository, "getTaskSubspaceInfo", int.class, info.taskId);
        if (metadata == null || Boolean.TRUE.equals(call(metadata, "isOverlayTask")) ||
                Boolean.TRUE.equals(call(metadata, "isDefaultEnvironmentTask"))) return null;
        Object task = call(metadata, "getSubspace");
        if (!Boolean.TRUE.equals(value(task, "isAttached")) ||
                !Boolean.TRUE.equals(value(task, "is2DRenderingEnabled")) ||
                !Boolean.TRUE.equals(call(task, "getSystemControlsWindow"))) return null;
        String visibility = String.valueOf(value(task, "getVisibility"));
        if (!visibility.equals("VISIBLE") && !visibility.equals("PARTIALLY_VISIBLE")) return null;
        Rect bounds = (Rect) call(field(field(info, "configuration"), "windowConfiguration"), "getBounds");
        SurfaceControl leash = (SurfaceControl) call(entry, "getLeash");
        Object window = call(task, "getCpmWindowNode");
        if (window == null || leash == null || !leash.isValid() || bounds.isEmpty()) return null;
        return new Target(window, leash, bounds.width(), bounds.height());
    }

    private boolean sample(Target target) throws Exception {
        Object builder = layerBuilder.getConstructor(SurfaceControl.class).newInstance(target.leash);
        call(builder, "setCaptureSecureLayers", boolean.class, false);
        call(builder, "setAllowProtected", boolean.class, false);
        call(builder, "setSourceCrop", Rect.class, new Rect(0, 0, target.width, target.height));
        call(builder, "setFrameScale", float.class, Math.min(1, 96f / Math.max(target.width, target.height)));
        Object result = screenCapture.getMethod("captureLayers", layerArgs).invoke(null, call(builder, "build"));
        if (result == null) return false;
        try (HardwareBuffer buffer = (HardwareBuffer) call(result, "getHardwareBuffer")) {
            if (buffer == null || Boolean.TRUE.equals(call(result, "containsSecureLayers")) ||
                    (buffer.getUsage() & HardwareBuffer.USAGE_PROTECTED_CONTENT) != 0) return false;
            Bitmap source = (Bitmap) call(result, "asBitmap");
            if (source == null) return false;
            Bitmap pixels = null, scaled = null;
            try {
                pixels = source.copy(Bitmap.Config.ARGB_8888, false);
                if (pixels == null) return false;
                scaled = Bitmap.createScaledBitmap(pixels, SAMPLE_SIZE, SAMPLE_SIZE, true);
                scaled.getPixels(frame, 0, SAMPLE_SIZE, 0, 0, SAMPLE_SIZE, SAMPLE_SIZE);
                return true;
            } finally {
                if (scaled != null && scaled != pixels) scaled.recycle();
                if (pixels != null) pixels.recycle();
                source.recycle();
            }
        }
    }

    private void draw(Target target, float reach) throws Exception {
        if (node == null) {
            node = nodeType.getConstructor(int.class).newInstance(cpm.getField("TARGET_SPACE_FLINGER").getInt(null));
            parent = target.window;
        }
        if (glowLayer == null) {
            glowLayer = new SurfaceControl.Builder().setName("gxr-window-ambient-surface")
                    .setBufferSize(GlowPixels.SIZE, GlowPixels.SIZE).setFormat(PixelFormat.RGBA_8888).build();
        }
        if (texture == null) texture = Bitmap.createBitmap(GlowPixels.SIZE, GlowPixels.SIZE, Bitmap.Config.ARGB_8888);
        texture.setPixels(glow, 0, GlowPixels.SIZE, 0, 0, GlowPixels.SIZE, GlowPixels.SIZE);
        Object buffer = graphicBuffer.getMethod("create", int.class, int.class, int.class, int.class)
                .invoke(null, GlowPixels.SIZE, GlowPixels.SIZE, PixelFormat.RGBA_8888,
                        graphicBuffer.getField("USAGE_HW_TEXTURE").getInt(null) |
                        graphicBuffer.getField("USAGE_SW_WRITE_OFTEN").getInt(null));
        if (buffer == null) throw new IllegalStateException("Glow buffer unavailable");
        try {
            Canvas canvas = (Canvas) call(buffer, "lockCanvas");
            if (canvas == null) throw new IllegalStateException("Glow buffer unavailable");
            try { canvas.drawBitmap(texture, null, new Rect(0, 0, GlowPixels.SIZE, GlowPixels.SIZE), replace); }
            finally { call(buffer, "unlockCanvasAndPost", Canvas.class, canvas); }
            float margin = Math.min(target.width, target.height) * reach;
            Object updates = updatesType.getConstructor().newInstance();
            try {
                update(updates, "setName", String.class, "gxr-window-ambient");
                update(updates, "setVisible", boolean.class, true);
                update(updates, "setWorldLocked", boolean.class, true);
                update(updates, "setIsAndroid2d", boolean.class, true);
                update(updates, "setCanReceiveInput", boolean.class, false);
                update(updates, "setEscapeCropVolume", boolean.class, true);
                update(updates, "setPanelDepthTestingState", boolean.class, false);
                update(updates, "setPanelBlendMode", int.class, cpm.getField("PANEL_BLEND_MODE_TRANSPARENT").getInt(null));
                update(updates, "setZ", int.class, -1);
                update(updates, "setParent", nodeType, parent);
                updatesType.getMethod("setPosition", nodeType, float.class, float.class, float.class)
                        .invoke(updates, node, 0f, 0f, -0.003f);
                update(updates, "setPixelsPerMeter", float.class, pixelsPerMeter);
                updatesType.getMethod("setScale", nodeType, float.class, float.class, float.class).invoke(updates, node,
                        (target.width + 2 * margin) / GlowPixels.SIZE, (target.height + 2 * margin) / GlowPixels.SIZE, 1f);
                call(updates, "apply");
            } finally { ((AutoCloseable) updates).close(); }
            // Like a stock caption, mirror a separate, cropped Android surface into the app's spatial graph.
            // Keep the layer outside the task's SurfaceControl tree so capture never feeds back into the glow.
            try (HardwareBuffer pixels = (HardwareBuffer) HardwareBuffer.class
                    .getMethod("createFromGraphicBuffer", graphicBuffer).invoke(null, buffer);
                 SurfaceControl.Transaction transaction = new SurfaceControl.Transaction()) {
                SurfaceControl.Transaction.class.getMethod("setMirrorCPMNode", SurfaceControl.class, nodeType)
                        .invoke(transaction, glowLayer, node);
                transaction.setCrop(glowLayer, new Rect(0, 0, GlowPixels.SIZE, GlowPixels.SIZE));
                transaction.setBuffer(glowLayer, pixels);
                transaction.setVisibility(glowLayer, true).apply();
            }
        } finally { call(buffer, "destroy"); }
    }

    private void clear() throws Exception {
        hasPrevious = false;
        if (glowLayer != null) {
            try (SurfaceControl.Transaction transaction = new SurfaceControl.Transaction()) {
                SurfaceControl.Transaction.class.getMethod("setMirrorCPMNode", SurfaceControl.class, nodeType)
                        .invoke(transaction, glowLayer, null);
                transaction.setVisibility(glowLayer, false).reparent(glowLayer, null).apply();
            }
            glowLayer.release();
            glowLayer = null;
        }
        if (node == null) return;
        Object updates = updatesType.getConstructor().newInstance();
        try {
            update(updates, "setVisible", boolean.class, false);
            update(updates, "setParent", nodeType, null);
            call(updates, "apply");
        } finally { ((AutoCloseable) updates).close(); }
        ((AutoCloseable) node).close();
        node = parent = null;
    }

    private void tick() {
        try {
            GlowPixels.Tuning settings = tuning;
            Target selected = !failed && settings.strength > 0 && active() ? target() : null;
            if (selected == null || !selected.window.equals(parent)) clear();
            if (selected != null) {
                lastWindow = selected.window;
                boolean sampled = sample(selected);
                Target current = sampled && active() ? target() : null;
                if (selected.matches(current)) {
                    GlowPixels.render(frame, SAMPLE_SIZE, SAMPLE_SIZE, (float) selected.width / selected.height, settings, glow);
                    if (hasPrevious && selected.width == previousWidth && selected.height == previousHeight &&
                            settings.reach == previousReach)
                        GlowPixels.smooth(previous, glow, settings.response);
                    draw(selected, settings.reach);
                    System.arraycopy(glow, 0, previous, 0, glow.length);
                    previousWidth = selected.width;
                    previousHeight = selected.height;
                    previousReach = settings.reach;
                    hasPrevious = true;
                } else clear();
            }
            if (closing) {
                clear();
                if (texture != null) texture.recycle();
                stopped = true;
                thread.quitSafely();
                return;
            }
        } catch (Exception problem) {
            if (!failed) Log.w("GxrAmbient", "Spatial ambient light unavailable", problem);
            failed = true;
            try { clear(); }
            catch (Exception cleanup) { /* Retry detaching on the next tick. */ }
        }
        worker.postDelayed(this::tick, INTERVAL_MS);
    }

    private void update(Object updates, String name, Class<?> type, Object value) throws Exception {
        updatesType.getMethod(name, nodeType, type).invoke(updates, node, value);
    }

    private static Object field(Object object, String name) throws Exception {
        for (Class<?> type = object.getClass(); type != null; type = type.getSuperclass()) {
            try {
                Field field = type.getDeclaredField(name);
                field.setAccessible(true);
                return field.get(object);
            } catch (NoSuchFieldException ignored) { /* Check the superclass. */ }
        }
        throw new NoSuchFieldException(name);
    }

    private static Object call(Object object, String method) throws Exception {
        return object.getClass().getMethod(method).invoke(object);
    }

    private static Object call(Object object, String method, Class<?> type, Object value) throws Exception {
        return object.getClass().getMethod(method, type).invoke(object, value);
    }

    private static Object value(Object object, String getter) throws Exception {
        Object flow = call(object, getter);
        return Class.forName("kotlinx.coroutines.flow.StateFlow", false, object.getClass().getClassLoader())
                .getMethod("getValue").invoke(flow);
    }

    private static final class Target {
        final Object window;
        final SurfaceControl leash;
        final int width, height;

        Target(Object window, SurfaceControl leash, int width, int height) {
            this.window = window;
            this.leash = leash;
            this.width = width;
            this.height = height;
        }

        boolean matches(Target other) {
            return other != null && window.equals(other.window) && leash == other.leash &&
                    width == other.width && height == other.height;
        }
    }
}
