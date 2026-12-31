package com.halo.blossomdepth;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.service.wallpaper.WallpaperService;
import android.view.SurfaceHolder;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

/** Depth-mapped live wallpaper. The source photograph is drawn without color processing. */
public class BlossomWallpaperService extends WallpaperService {
    @Override public Engine onCreateEngine() { return new ParallaxEngine(); }

    private class ParallaxEngine extends Engine implements SensorEventListener {
        // Dense enough for fine branches and blossoms, while remaining practical on mid-range phones.
        private static final int COLS = 96, ROWS = 170;
        private static final float MAX_PARALLAX = 0.075f; // 7.5% of the shorter screen dimension
        private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
        private final Handler handler = new Handler(Looper.getMainLooper());
        private SensorManager sensors;
        private Sensor motionSensor;
        private Bitmap source, depthSource, screenBitmap, screenDepth;
        private float[] mesh;
        private int width, height, marginX, marginY;
        private float tiltX, tiltY, targetX, targetY;
        private boolean visible, redrawQueued;
        private long lastFrame;
        private final float[] rotation = new float[9];
        private final float[] orientation = new float[3];
        private final Runnable redraw = new Runnable() {
            @Override public void run() { redrawQueued = false; drawFrame(); }
        };

        ParallaxEngine() {
            // Decode the exact supplied source asset. No tint, brightness, contrast, saturation,
            // color matrix, alpha overlay, or color filter is applied.
            source = BitmapFactory.decodeResource(getResources(), R.drawable.wallpaper);
            depthSource = BitmapFactory.decodeResource(getResources(), R.drawable.depth);
            sensors = (SensorManager)getSystemService(SENSOR_SERVICE);
            motionSensor = sensors.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
            if (motionSensor == null) motionSensor = sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            setTouchEventsEnabled(false);
        }

        @Override public void onSurfaceChanged(SurfaceHolder holder, int format, int w, int h) {
            super.onSurfaceChanged(holder, format, w, h);
            width = w; height = h;
            prepareBitmaps();
            buildMesh();
            drawFrame();
        }

        // Scale-to-fill with a hidden overscan border so strong parallax never exposes empty edges.
        private Bitmap centerCrop(Bitmap input, int w, int h) {
            float scale = Math.max((float)w/input.getWidth(), (float)h/input.getHeight());
            int sw = Math.max(w, Math.round(input.getWidth()*scale));
            int sh = Math.max(h, Math.round(input.getHeight()*scale));
            Bitmap scaled = Bitmap.createScaledBitmap(input, sw, sh, true);
            int left = (sw-w)/2, top = (sh-h)/2;
            Bitmap out = Bitmap.createBitmap(scaled, left, top, w, h);
            if (scaled != input && scaled != out) scaled.recycle();
            return out;
        }

        private void prepareBitmaps() {
            if (width <= 0 || height <= 0 || source == null || depthSource == null) return;
            if (screenBitmap != null) screenBitmap.recycle();
            if (screenDepth != null) screenDepth.recycle();
            int overscan = Math.round(Math.min(width, height) * MAX_PARALLAX * 1.25f);
            marginX = overscan;
            marginY = overscan;
            screenBitmap = centerCrop(source, width + marginX*2, height + marginY*2);
            screenDepth = centerCrop(depthSource, width + marginX*2, height + marginY*2);
        }

        private void buildMesh() {
            mesh = new float[(COLS+1)*(ROWS+1)*2];
            for (int y=0; y<=ROWS; y++) for (int x=0; x<=COLS; x++) {
                int i=(y*(COLS+1)+x)*2;
                mesh[i] = -marginX + (width + marginX*2)*x/(float)COLS;
                mesh[i+1] = -marginY + (height + marginY*2)*y/(float)ROWS;
            }
        }

        @Override public void onVisibilityChanged(boolean isVisible) {
            visible = isVisible;
            if (visible) {
                if (motionSensor != null) sensors.registerListener(this, motionSensor, SensorManager.SENSOR_DELAY_GAME);
                drawFrame();
            } else {
                sensors.unregisterListener(this);
                handler.removeCallbacks(redraw);
                redrawQueued = false;
            }
        }

        @Override public void onDestroy() {
            visible = false;
            sensors.unregisterListener(this);
            handler.removeCallbacks(redraw);
            if (screenBitmap != null) screenBitmap.recycle();
            if (screenDepth != null) screenDepth.recycle();
            if (source != null) source.recycle();
            if (depthSource != null) depthSource.recycle();
            super.onDestroy();
        }

        @Override public void onSensorChanged(SensorEvent event) {
            if (event.sensor.getType() == Sensor.TYPE_ROTATION_VECTOR) {
                SensorManager.getRotationMatrixFromVector(rotation, event.values);
                SensorManager.getOrientation(rotation, orientation);
                // Yaw and pitch respond to the actual device pose; clamp extreme angles for comfort.
                targetX = clamp(-orientation[2] / 0.55f, -1f, 1f);
                targetY = clamp( orientation[1] / 0.55f, -1f, 1f);
            } else if (event.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
                targetX = clamp(-event.values[0] / 7.0f, -1f, 1f);
                targetY = clamp( event.values[1] / 7.0f, -1f, 1f);
            }
            // Frame-rate independent smoothing keeps motion fluid without feeling delayed.
            tiltX += (targetX-tiltX)*0.18f;
            tiltY += (targetY-tiltY)*0.18f;
            if (visible && !redrawQueued) { redrawQueued = true; handler.post(redraw); }
        }
        private float clamp(float v, float min, float max) { return Math.max(min, Math.min(max, v)); }
        @Override public void onAccuracyChanged(Sensor sensor, int accuracy) { }

        private void drawFrame() {
            if (!visible || screenBitmap == null || screenDepth == null || mesh == null) return;
            long now = SystemClock.uptimeMillis();
            long elapsed = now-lastFrame;
            if (elapsed < 16) {
                if (!redrawQueued) { redrawQueued = true; handler.postDelayed(redraw, 16-elapsed); }
                return;
            }
            lastFrame = now;
            float maxShift = Math.min(width, height) * MAX_PARALLAX;
            int dw = screenDepth.getWidth(), dh = screenDepth.getHeight();
            for (int y=0; y<=ROWS; y++) for (int x=0; x<=COLS; x++) {
                int i=(y*(COLS+1)+x)*2;
                int sx = Math.min(dw-1, Math.max(0, x*dw/COLS));
                int sy = Math.min(dh-1, Math.max(0, y*dh/ROWS));
                int gray = screenDepth.getPixel(sx, sy) & 0xff;
                // Depth image: white = close foreground (tree/blossoms), black = distant background.
                float depth = gray / 255f;
                float influence = depth * depth;
                float baseX = -marginX + (width + marginX*2)*x/(float)COLS;
                float baseY = -marginY + (height + marginY*2)*y/(float)ROWS;
                mesh[i]   = baseX + tiltX * maxShift * influence;
                mesh[i+1] = baseY + tiltY * maxShift * influence;
            }
            SurfaceHolder holder = getSurfaceHolder();
            Canvas canvas = null;
            try {
                canvas = holder.lockCanvas();
                if (canvas != null) {
                    canvas.drawColor(0xff000000);
                    canvas.drawBitmapMesh(screenBitmap, COLS, ROWS, mesh, 0, null, 0, paint);
                }
            } catch (RuntimeException ignored) {
            } finally {
                if (canvas != null) holder.unlockCanvasAndPost(canvas);
            }
        }
    }
}
