package ch.plum.pizzatower;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.SparseArray;
import android.view.MotionEvent;
import android.view.View;

/**
 * Ergonomic 2D platformer on-screen XInput pad tailored for Pizza Tower:
 *  - Left: responsive 8-way D-Pad + analog stick (smooth sliding across directions)
 *  - Right: large JUMP (A), GRAB (X), MACH RUN (RT+RB), TAUNT (Y), B, and MENU (Start).
 */
public class PadView extends View {
    static final int DPAD_UP = 0x1, DPAD_DOWN = 0x2, DPAD_LEFT = 0x4, DPAD_RIGHT = 0x8;
    static final int START = 0x10, BACK = 0x20, RB = 0x200;
    static final int A = 0x1000, B = 0x2000, X = 0x4000, Y = 0x8000;
    static final int RT = 1 << 17;

    private static final class Btn {
        final String label; final int bits; final RectF r = new RectF(); final boolean round;
        Btn(String label, int bits, boolean round) { this.label = label; this.bits = bits; this.round = round; }
    }

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Btn[] btns;
    private final String labelShow, labelHide;
    private final RectF toggle = new RectF();
    private boolean shown = true;

    private final SparseArray<Integer> owner = new SparseArray<>();
    private float lCx, lCy, stickR, lx, ly;
    private int held;

    public PadView(Context c) {
        super(c);
        this.labelShow = c.getString(R.string.pad_show);
        this.labelHide = c.getString(R.string.pad_hide);
        this.btns = new Btn[] {
            new Btn(c.getString(R.string.pad_jump), A, true),
            new Btn(c.getString(R.string.pad_grab), X, true),
            new Btn(c.getString(R.string.pad_taunt), Y, true),
            new Btn(c.getString(R.string.pad_shoot), B, true),
            new Btn(c.getString(R.string.pad_mach), RT | RB, false),
            new Btn(c.getString(R.string.pad_pause), START, false),
            new Btn("▲", DPAD_UP, false),
            new Btn("▼", DPAD_DOWN, false),
            new Btn("◀", DPAD_LEFT, false),
            new Btn("▶", DPAD_RIGHT, false),
        };
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(3f);
        stroke.setColor(Color.argb(185, 255, 232, 185));
        text.setColor(Color.argb(235, 255, 248, 230));
        text.setTextAlign(Paint.Align.CENTER);
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        float u = Math.min(w, h) / 12f;
        // Left movement pad (D-pad cross + analog stick inside)
        stickR = u * 1.95f;
        lCx = u * 2.5f; lCy = h - u * 2.7f;
        float ds = u * 0.85f;
        btns[6].r.set(lCx - ds * 0.65f, lCy - ds * 2.1f, lCx + ds * 0.65f, lCy - ds * 0.7f);
        btns[7].r.set(lCx - ds * 0.65f, lCy + ds * 0.7f, lCx + ds * 0.65f, lCy + ds * 2.1f);
        btns[8].r.set(lCx - ds * 2.1f, lCy - ds * 0.65f, lCx - ds * 0.7f, lCy + ds * 0.65f);
        btns[9].r.set(lCx + ds * 0.7f, lCy - ds * 0.65f, lCx + ds * 2.1f, lCy + ds * 0.65f);

        // Right platformer cluster: big JUMP (A) bottom-center, GRAB (X) left, TAUNT (Y) top, B right
        float rx = w - u * 2.8f, ry = h - u * 2.8f;
        float bBig = u * 0.92f, bMed = u * 0.78f, spread = u * 1.45f;
        btns[0].r.set(rx - bBig, ry + spread * 0.78f - bBig, rx + bBig, ry + spread * 0.78f + bBig); // JUMP (A)
        btns[1].r.set(rx - spread - bMed, ry - bMed, rx - spread + bMed, ry + bMed);                  // GRAB (X)
        btns[2].r.set(rx - bMed, ry - spread * 0.92f - bMed, rx + bMed, ry - spread * 0.92f + bMed);  // TAUNT (Y)
        btns[3].r.set(rx + spread * 0.95f - bMed, ry - bMed, rx + spread * 0.95f + bMed, ry + bMed);  // B

        // Huge MACH RUN pill right above right cluster (easy to hold while jumping/grabbing)
        float mw = u * 3.0f, mh = u * 1.15f;
        btns[4].r.set(w - u * 0.55f - mw, h - u * 6.55f, w - u * 0.55f, h - u * 6.55f + mh);

        // Top-center Menu (Start) & top-right Pad toggle
        btns[5].r.set(w / 2f - u * 1.3f, u * 0.35f, w / 2f + u * 1.3f, u * 1.15f);
        toggle.set(w - u * 2.1f, u * 0.35f, w - u * 0.35f, u * 1.15f);
        text.setTextSize(u * 0.38f);
    }

    @Override protected void onDraw(Canvas cv) {
        fill.setColor(Color.argb(105, 36, 16, 16));
        cv.drawRoundRect(toggle, 12, 12, fill);
        cv.drawRoundRect(toggle, 12, 12, stroke);
        cv.drawText(shown ? labelHide : labelShow, toggle.centerX(), toggle.centerY() + text.getTextSize() / 3, text);
        if (!shown) return;

        // Subtle movement ring behind D-pad
        fill.setColor(Color.argb(40, 255, 255, 255));
        cv.drawCircle(lCx, lCy, stickR, fill);
        cv.drawCircle(lCx, lCy, stickR, stroke);

        for (int i = 0; i < btns.length; i++) {
            Btn b = btns[i];
            boolean down = (held & b.bits) != 0;
            if (i == 4) fill.setColor(down ? Color.argb(190, 245, 92, 42) : Color.argb(100, 145, 36, 22));
            else fill.setColor(down ? Color.argb(175, 250, 196, 62) : Color.argb(80, 28, 16, 28));
            if (b.round) { cv.drawOval(b.r, fill); cv.drawOval(b.r, stroke); }
            else { cv.drawRoundRect(b.r, 14, 14, fill); cv.drawRoundRect(b.r, 14, 14, stroke); }
            cv.drawText(b.label, b.r.centerX(), b.r.centerY() + text.getTextSize() / 3, text);
        }
    }

    private int hit(float x, float y) {
        if (toggle.contains(x, y)) return -3;
        if (!shown) return Integer.MIN_VALUE;
        // Check action buttons first (0..5)
        for (int i = 0; i < 6; i++) {
            RectF r = new RectF(btns[i].r);
            r.inset(-r.width() * 0.14f, -r.height() * 0.14f);
            if (r.contains(x, y)) return i;
        }
        // Left D-pad / thumb zone: treat whole circle as smooth 8-way slide pad (-1)
        float ldx = x - lCx, ldy = y - lCy;
        if (ldx * ldx + ldy * ldy < stickR * stickR * 1.9f) return -1;
        return Integer.MIN_VALUE;
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        int a = e.getActionMasked(), idx = e.getActionIndex(), id = e.getPointerId(idx);
        switch (a) {
        case MotionEvent.ACTION_DOWN: case MotionEvent.ACTION_POINTER_DOWN: {
            int h = hit(e.getX(idx), e.getY(idx));
            if (h == Integer.MIN_VALUE) return a != MotionEvent.ACTION_DOWN || owner.size() > 0;
            if (h == -3) { shown = !shown; release(); invalidate(); return true; }
            owner.put(id, h);
            if (h >= 0) { held |= btns[h].bits; send(); }
            move(e);
            return true;
        }
        case MotionEvent.ACTION_MOVE:
            move(e);
            return true;
        case MotionEvent.ACTION_UP: case MotionEvent.ACTION_POINTER_UP: case MotionEvent.ACTION_CANCEL: {
            Integer h = owner.get(id);
            owner.remove(id);
            if (a == MotionEvent.ACTION_CANCEL || a == MotionEvent.ACTION_UP) owner.clear();
            if (h != null) {
                if (h == -1) { lx = 0; ly = 0; held &= ~(DPAD_UP | DPAD_DOWN | DPAD_LEFT | DPAD_RIGHT); }
                else if (h >= 0) held &= ~btns[h].bits;
            }
            if (owner.size() == 0) { held = 0; lx = ly = 0; }
            send();
            return true;
        }
        }
        return true;
    }

    private void move(MotionEvent e) {
        boolean changed = false;
        for (int i = 0; i < e.getPointerCount(); i++) {
            Integer h = owner.get(e.getPointerId(i));
            if (h == null) continue;
            if (h == -1) {
                float dx = (e.getX(i) - lCx) / stickR, dy = (e.getY(i) - lCy) / stickR;
                float m = (float) Math.hypot(dx, dy);
                if (m > 1) { dx /= m; dy /= m; }
                int dpad = 0;
                if (dx < -0.28f) dpad |= DPAD_LEFT;
                if (dx > 0.28f) dpad |= DPAD_RIGHT;
                if (dy < -0.38f) dpad |= DPAD_UP;
                if (dy > 0.38f) dpad |= DPAD_DOWN;
                int prev = held & (DPAD_UP | DPAD_DOWN | DPAD_LEFT | DPAD_RIGHT);
                if (dx != lx || -dy != ly || dpad != prev) {
                    lx = dx; ly = -dy;
                    held = (held & ~(DPAD_UP | DPAD_DOWN | DPAD_LEFT | DPAD_RIGHT)) | dpad;
                    changed = true;
                }
            }
        }
        if (changed) send();
    }

    private void release() { owner.clear(); held = 0; lx = ly = 0; send(); }

    private void send() {
        int rtVal = (held & RT) != 0 ? 255 : 0;
        GameActivity.nativeSetPad(held & 0xFFFF, 0, rtVal, (int) (lx * 32767), (int) (ly * 32767), 0, 0);
        invalidate();
    }
}
