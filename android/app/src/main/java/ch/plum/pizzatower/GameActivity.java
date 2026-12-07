package ch.plum.pizzatower;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.view.ViewGroup;
import android.widget.RelativeLayout;

import org.libsdl.app.SDLActivity;

/**
 * Runs Pizza Tower on Android: SDL3 hosts the window, audio, and hardware gamepads;
 * libmain.so runs the clean-room Win64 runtime + Cranelift ARM64 JIT + FMOD Studio (WASAPI)
 * + Direct3D 11 via DXVK Native.
 */
public class GameActivity extends SDLActivity {
    /** Native 1:1 Pizza Tower pixel-art canvas (16:9 fullscreen with zero black borders). */
    static final int NATIVE_W = 960;
    static final int NATIVE_H = 540;

    @Override protected String[] getLibraries() {
        return new String[] { "SDL3", "main" };
    }

    @Override protected String[] getArguments() {
        return new String[] { Launcher.gameDir(this).getAbsolutePath(), Launcher.userDir(this).getAbsolutePath() };
    }

    /** On-screen platformer gamepad state for XInput pad 0 (PadView); implemented in android_main.c. */
    static native void nativeSetPad(int buttons, int lt, int rt, int lx, int ly, int rx, int ry);

    @Override protected void onCreate(Bundle b) {
        VkDriver.writeConf(this);
        // A harvested AOT cache shipped in the assets is installed before the JIT opens it; the
        // Lazy JIT keeps compiling anything the cache does not contain.
        JitCache.installFromAssets(this);
        super.onCreate(b);
        if (mSurface == null) return;
        if (mLayout != null)
            mLayout.addView(new PadView(this),
                    new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        SharedPreferences prefs = getSharedPreferences(Launcher.PREFS, MODE_PRIVATE);
        if (prefs.getBoolean(Launcher.PREF_FULL_RES, false)) return;
        Log.i("PizzaTower", "render surface " + NATIVE_W + "x" + NATIVE_H + " (1:1 fullscreen)");
        mSurface.setLayoutParams(new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        mSurface.getHolder().setFixedSize(NATIVE_W, NATIVE_H);
        nativeSetenv("W64_RENDER_SIZE", NATIVE_W + "x" + NATIVE_H);
    }
}
