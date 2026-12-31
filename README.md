# Blossom Depth — Live Depth Parallax Wallpaper

This Android live wallpaper uses the exact original JPEG supplied by the user. The photograph is not recolored, brightened, sharpened, filtered, or otherwise processed. Only the separate grayscale depth map drives the motion.

## What's improved in v1.1

- Exact original photo asset, byte-for-byte copied from the uploaded image.
- Higher-resolution 96 × 170 mesh for finer movement around branches and blossoms.
- Rotation-vector sensor support (with accelerometer fallback) for responsive device-tilt tracking.
- Stronger depth-dependent parallax and hidden overscan to prevent empty edges while moving.
- Motion smoothing and sensor use only while the live wallpaper is visible.

The effect is a real-time depth-mapped 2D mesh parallax, not a fully reconstructed 3D model. The tree and blossoms move more than the distant mist and mountains.

## Build

- Android Studio: open this folder and build the `app` debug variant.
- GitHub Actions: push the project to a GitHub repository; the workflow `.github/workflows/build.yml` builds the APK and publishes it as the `BlossomDepth-APK` artifact. It can also be started manually from the Actions tab.

Requirements: Android SDK 35 and JDK 17. Minimum Android version: 6.0 (API 23).

## Install and apply

Install `app-debug.apk`, open **Blossom Depth**, tap **Preview & Set Wallpaper**, then choose Home screen or both screens in Android's wallpaper preview.
