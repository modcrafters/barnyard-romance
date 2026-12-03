package net.modcrafters.minecraft.barnyardromance.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

// The light grey bevelled panel behind vanilla containers, drawn with fills so no texture can go missing.
public final class ClassicPanel {
    public static final int OUTLINE = 0xFF000000;
    public static final int LIGHT = 0xFFFFFFFF;
    public static final int FACE = 0xFFC6C6C6;
    public static final int SHADOW = 0xFF555555;

    private ClassicPanel() {
    }

    public static final class Rect {
        private final int x0;
        private final int y0;
        private final int x1;
        private final int y1;
        private final int color;

        public Rect(int x0, int y0, int x1, int y1, int color) {
            this.x0 = x0;
            this.y0 = y0;
            this.x1 = x1;
            this.y1 = y1;
            this.color = color;
        }

        public int x0() {
            return x0;
        }

        public int y0() {
            return y0;
        }

        public int x1() {
            return x1;
        }

        public int y1() {
            return y1;
        }

        public int color() {
            return color;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof Rect)) {
                return false;
            }
            Rect other = (Rect) o;
            return x0 == other.x0 && y0 == other.y0 && x1 == other.x1 && y1 == other.y1 && color == other.color;
        }

        @Override
        public int hashCode() {
            return Objects.hash(x0, y0, x1, y1, color);
        }

        @Override
        public String toString() {
            return "Rect[x0=" + x0 + ", y0=" + y0 + ", x1=" + x1 + ", y1=" + y1 + ", color=" + color + "]";
        }
    }

    public static List<Rect> rects(int w, int h) {
        List<Rect> rects = new ArrayList<>();
        rects.add(new Rect(3, 3, w - 3, h - 3, FACE));
        rects.add(new Rect(w - 3, 2, w - 2, 3, FACE));
        rects.add(new Rect(2, h - 3, 3, h - 2, FACE));

        rects.add(new Rect(2, 1, w - 3, 2, LIGHT));
        rects.add(new Rect(1, 2, w - 3, 3, LIGHT));
        rects.add(new Rect(1, 3, 3, h - 3, LIGHT));
        rects.add(new Rect(3, 3, 4, 4, LIGHT));

        rects.add(new Rect(w - 3, 3, w - 1, h - 3, SHADOW));
        rects.add(new Rect(3, h - 3, w - 1, h - 2, SHADOW));
        rects.add(new Rect(3, h - 2, w - 2, h - 1, SHADOW));
        rects.add(new Rect(w - 4, h - 4, w - 3, h - 3, SHADOW));

        rects.add(new Rect(2, 0, w - 3, 1, OUTLINE));
        rects.add(new Rect(1, 1, 2, 2, OUTLINE));
        rects.add(new Rect(w - 3, 1, w - 2, 2, OUTLINE));
        rects.add(new Rect(0, 2, 1, h - 3, OUTLINE));
        rects.add(new Rect(w - 2, 2, w - 1, 3, OUTLINE));
        rects.add(new Rect(w - 1, 3, w, h - 2, OUTLINE));
        rects.add(new Rect(1, h - 3, 2, h - 2, OUTLINE));
        rects.add(new Rect(2, h - 2, 3, h - 1, OUTLINE));
        rects.add(new Rect(w - 2, h - 2, w - 1, h - 1, OUTLINE));
        rects.add(new Rect(3, h - 1, w - 2, h, OUTLINE));
        return rects;
    }
}
