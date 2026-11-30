package local.gxr.curvature;

import android.view.View;
import java.lang.ref.WeakReference;

/** Hides caption artwork without removing its hover and drag target from layout. */
public final class CaptionVisibility implements AutoCloseable {
    private final WeakReference<View> view;
    private final float stockAlpha;
    private volatile boolean closing;
    private volatile boolean enabled = true;
    private volatile boolean restored;
    private volatile String error;
    private final Runnable hide = () -> apply(0f, false);
    private final Runnable show;
    private final Runnable restore;

    public CaptionVisibility(View target) {
        if (target == null) throw new IllegalArgumentException("Missing caption view");
        view = new WeakReference<>(target);
        stockAlpha = target.getAlpha();
        show = () -> apply(stockAlpha, false);
        restore = () -> apply(stockAlpha, true);
    }

    private void apply(float alpha, boolean cleanup) {
        if (closing && !cleanup) return;
        try {
            View target = view.get();
            if (target != null) target.setAlpha(alpha);
            if (cleanup) restored = true;
            error = null;
        } catch (RuntimeException failure) { error = failure.toString(); }
    }

    private void post(Runnable task, long delay) {
        View target = view.get();
        if (target == null) return;
        target.removeCallbacks(hide);
        target.removeCallbacks(show);
        if (!target.postDelayed(task, delay)) throw new IllegalStateException("Caption owner stopped");
    }

    public void setEnabled(boolean value) {
        enabled = value;
        if (!closing) post(value ? hide : show, 0);
    }

    public void hide() { if (!closing && enabled) post(hide, 0); }

    public void hover(boolean exiting) {
        if (!closing && enabled) post(exiting ? hide : show, exiting ? 500 : 0);
    }

    public boolean owns(View candidate) { return view.get() == candidate; }

    public boolean isCollected() { return view.get() == null; }

    public String getLastError() { return error; }

    public boolean isRestored() { return restored || view.get() == null; }

    @Override public void close() {
        closing = true;
        View target = view.get();
        if (target == null) { restored = true; return; }
        if (restored) return;
        // Detached views have no live surface; retain a queued restore for reattachment.
        boolean detached = !target.isAttachedToWindow();
        post(restore, 0);
        if (detached) restored = true;
    }
}
