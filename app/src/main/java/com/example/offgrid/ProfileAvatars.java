package com.example.offgrid;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.widget.ImageView;

import java.util.Locale;

/** Small original illustrations drawn at the display size without bitmap assets. */
final class ProfileAvatars {
    static final String[] NAMES = {
        "Initials", "Fox", "Raccoon", "Owl", "Robot", "Astronaut", "Frog"
    };
    private static final int[] BACKGROUNDS = {
        0xff243b50, 0xff522b38, 0xff303c61, 0xff503b61, 0xff234a60, 0xff303760, 0xff234b42
    };

    static int valid(int value) {
        return value >= 1 && value < NAMES.length ? value : 0;
    }

    static void bind(ImageView view, int choice, String name) {
        view.setImageDrawable(new Face(valid(choice), name));
    }

    private static final class Face extends Drawable {
        private static final int INK = 0xff142439, WHITE = 0xfffff3dc;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int choice;
        private final String name;

        Face(int choice, String name) {
            this.choice = choice;
            this.name = name.trim();
        }

        @Override
        public void draw(Canvas canvas) {
            canvas.save();
            canvas.translate(getBounds().left, getBounds().top);
            canvas.scale(getBounds().width() / 64f, getBounds().height() / 64f);
            circle(canvas, 32, 32, 32, BACKGROUNDS[choice]);
            switch (choice) {
                case 1:
                    polygon(
                            canvas,
                            0xffffa454,
                            14,
                            12,
                            29,
                            24,
                            35,
                            24,
                            50,
                            12,
                            49,
                            43,
                            32,
                            54,
                            15,
                            43);
                    polygon(canvas, WHITE, 15, 36, 32, 43, 49, 36, 46, 47, 32, 54, 18, 47);
                    eyes(canvas, 33);
                    circle(canvas, 32, 45, 3, INK);
                    break;
                case 2:
                    circle(canvas, 19, 22, 8, 0xffa4b5ce);
                    circle(canvas, 45, 22, 8, 0xffa4b5ce);
                    oval(canvas, 13, 18, 51, 51, 0xffa4b5ce);
                    oval(canvas, 15, 27, 49, 41, INK);
                    circle(canvas, 24, 33, 2, WHITE);
                    circle(canvas, 40, 33, 2, WHITE);
                    circle(canvas, 32, 43, 3, INK);
                    break;
                case 3:
                    oval(canvas, 13, 15, 51, 54, 0xffc4a0f1);
                    circle(canvas, 24, 31, 10, WHITE);
                    circle(canvas, 40, 31, 10, WHITE);
                    eyes(canvas, 31);
                    polygon(canvas, 0xffffb361, 28, 39, 36, 39, 32, 46);
                    break;
                case 4:
                    rect(canvas, 30, 10, 34, 23, 2, 0xff95e4f8);
                    circle(canvas, 32, 12, 4, 0xffffc16d);
                    rect(canvas, 13, 22, 51, 50, 8, 0xff95e4f8);
                    rect(canvas, 18, 27, 46, 45, 5, INK);
                    circle(canvas, 25, 35, 3, 0xffffc16d);
                    circle(canvas, 39, 35, 3, 0xffffc16d);
                    break;
                case 5:
                    circle(canvas, 32, 32, 22, WHITE);
                    oval(canvas, 15, 20, 49, 44, 0xff30547b);
                    circle(canvas, 23, 28, 3, 0xffa5efff);
                    polygon(
                            canvas,
                            0xffffba72,
                            43,
                            14,
                            45,
                            18,
                            49,
                            19,
                            45,
                            21,
                            43,
                            25,
                            41,
                            21,
                            37,
                            19,
                            41,
                            18);
                    break;
                case 6:
                    circle(canvas, 22, 24, 9, 0xff9ce28b);
                    circle(canvas, 42, 24, 9, 0xff9ce28b);
                    oval(canvas, 11, 23, 53, 50, 0xff9ce28b);
                    circle(canvas, 22, 23, 2.5f, INK);
                    circle(canvas, 42, 23, 2.5f, INK);
                    oval(canvas, 25, 38, 39, 43, INK);
                    break;
                default:
                    StringBuilder initials = new StringBuilder();
                    if (name.equals("Unknown contact")) initials.append('?');
                    else
                        for (String word : name.split("\\s+")) {
                            if (!word.isEmpty()) initials.appendCodePoint(word.codePointAt(0));
                            if (initials.codePointCount(0, initials.length()) == 2) break;
                        }
                    paint.setColor(WHITE);
                    paint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
                    paint.setTextSize(22);
                    paint.setTextAlign(Paint.Align.CENTER);
                    canvas.drawText(
                            initials.length() == 0
                                    ? "?"
                                    : initials.toString().toUpperCase(Locale.ROOT),
                            32,
                            40,
                            paint);
            }
            canvas.restore();
        }

        private void eyes(Canvas c, float y) {
            circle(c, 24, y, 2.7f, INK);
            circle(c, 40, y, 2.7f, INK);
        }

        private void circle(Canvas c, float x, float y, float r, int color) {
            paint.setColor(color);
            c.drawCircle(x, y, r, paint);
        }

        private void oval(Canvas c, float l, float t, float r, float b, int color) {
            paint.setColor(color);
            c.drawOval(l, t, r, b, paint);
        }

        private void rect(Canvas c, float l, float t, float r, float b, float radius, int color) {
            paint.setColor(color);
            c.drawRoundRect(l, t, r, b, radius, radius, paint);
        }

        private void polygon(Canvas c, int color, float... points) {
            Path path = new Path();
            path.moveTo(points[0], points[1]);
            for (int i = 2; i < points.length; i += 2) path.lineTo(points[i], points[i + 1]);
            path.close();
            paint.setColor(color);
            c.drawPath(path, paint);
        }

        @Override
        public void setAlpha(int alpha) {}

        @Override
        public void setColorFilter(ColorFilter filter) {}

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    private ProfileAvatars() {}
}
