package dev.nextboard;

import android.annotation.SuppressLint;
import android.graphics.Bitmap;
import android.graphics.Matrix;
import android.graphics.SurfaceTexture;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CaptureRequest;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.util.Size;
import android.view.Gravity;
import android.view.Surface;
import android.view.TextureView;
import android.widget.FrameLayout;
import java.util.List;

/** What the phone's camera sees, filling this view. The camera is on only while the view is in a window. */
@SuppressLint({ "ViewConstructor", "MissingPermission" })
final class Camera extends FrameLayout implements TextureView.SurfaceTextureListener {
    private final TextureView view;
    private final Runnable failed;
    private final Handler main = new Handler(Looper.getMainLooper());
    private CameraDevice device;
    private Bitmap full;
    /** Upright, with the phone upright. */
    private int wide, high;
    private float scale;
    private boolean gone;

    Camera(Deck d, Runnable failed) {
        super(d.getContext());
        this.failed = failed;
        view = new TextureView(getContext());
        view.setSurfaceTextureListener(this);
        addView(view, new LayoutParams(1, 1, Gravity.CENTER));
    }

    @Override public void onSurfaceTextureAvailable(SurfaceTexture t, int w, int h) { if (device == null && !gone) try { open(t); } catch (Throwable e) { fail(e); } }
    @Override public void onSurfaceTextureSizeChanged(SurfaceTexture t, int w, int h) { }
    @Override public void onSurfaceTextureUpdated(SurfaceTexture t) { }
    @Override public boolean onSurfaceTextureDestroyed(SurfaceTexture t) { close(); return true; }
    @Override protected void onDetachedFromWindow() { close(); super.onDetachedFromWindow(); }
    private void close() { gone = true; if (device != null) device.close(); device = null; }
    private void fail(Throwable e) { Log.e(Start.TAG, "camera", e); if (!gone) { close(); failed.run(); } }

    private void open(SurfaceTexture t) throws CameraAccessException {
        CameraManager m = getContext().getSystemService(CameraManager.class);
        String id = null;
        for (String i : m.getCameraIdList()) if (id == null || m.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING) != CameraCharacteristics.LENS_FACING_BACK) id = i;
        if (id == null) throw new IllegalStateException("no camera");
        CameraCharacteristics c = m.getCameraCharacteristics(id);
        Size best = null;
        for (Size s : c.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP).getOutputSizes(SurfaceTexture.class))
            if (s.getWidth() <= 1920 && s.getHeight() <= 1080 && (best == null || s.getWidth() * s.getHeight() > best.getWidth() * best.getHeight())) best = s;
        t.setDefaultBufferSize(best.getWidth(), best.getHeight());
        boolean lies = c.get(CameraCharacteristics.SENSOR_ORIENTATION) % 180 != 0;
        wide = lies ? best.getHeight() : best.getWidth();
        high = lies ? best.getWidth() : best.getHeight();
        fit();
        Surface to = new Surface(t);
        m.openCamera(id, new CameraDevice.StateCallback() {
            @Override public void onOpened(CameraDevice d) {
                if (gone) { d.close(); return; }
                device = d;
                try {
                    CaptureRequest.Builder r = d.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
                    r.addTarget(to);
                    r.set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE);
                    d.createCaptureSession(List.of(to), new CameraCaptureSession.StateCallback() {
                        @Override public void onConfigured(CameraCaptureSession s) { try { if (!gone) s.setRepeatingRequest(r.build(), null, main); } catch (Exception e) { fail(e); } }
                        @Override public void onConfigureFailed(CameraCaptureSession s) { fail(new IllegalStateException("not configured")); }
                    }, main);
                } catch (Exception e) { fail(e); }
            }
            @Override public void onDisconnected(CameraDevice d) { d.close(); fail(new IllegalStateException("taken by another app")); }
            @Override public void onError(CameraDevice d, int why) { d.close(); fail(new IllegalStateException("error " + why)); }
        }, main);
    }

    private int turned() { return getDisplay() == null ? 0 : getDisplay().getRotation(); }
    @Override protected void onSizeChanged(int w, int h, int a, int b) { super.onSizeChanged(w, h, a, b); fit(); }
    /** Fill this view without pulling the picture out of shape: what is too much lies outside. */
    private void fit() {
        if (wide == 0 || getWidth() == 0) return;
        boolean side = turned() % 2 != 0;
        scale = Math.max((float) getWidth() / (side ? high : wide), (float) getHeight() / (side ? wide : high));
        LayoutParams p = new LayoutParams(Math.round(wide * scale), Math.round(high * scale), Gravity.CENTER);
        view.setRotation(-90 * turned());
        post(() -> view.setLayoutParams(p));
    }

    /** What is seen now, upright. Null: nothing yet. On the main thread. */
    Bitmap frame() {
        if (device == null || scale == 0 || !view.isAvailable()) return null;
        if (full == null) full = Bitmap.createBitmap(wide, high, Bitmap.Config.ARGB_8888);
        view.getBitmap(full);
        if (full.getPixel(wide / 2, high / 2) >>> 24 == 0) return null; // no picture came yet
        boolean side = turned() % 2 != 0;
        int w = Math.min(wide, Math.round((side ? getHeight() : getWidth()) / scale)), h = Math.min(high, Math.round((side ? getWidth() : getHeight()) / scale));
        Matrix m = new Matrix();
        m.setRotate(-90 * turned());
        Bitmap b = Bitmap.createBitmap(full, (wide - w) / 2, (high - h) / 2, w, h, m, false);
        return b == full ? full.copy(Bitmap.Config.ARGB_8888, false) : b;
    }
}
