# -*- coding: utf-8 -*-
import io

P = r"C:\goupibxb\mathapp\android\src\com\gpbxbxh\math\BoardView.java"
s = io.open(P, encoding="utf-8").read()
start = s.index("    private void handleTap(float x, float y) {")
new = '''    private void handleTap(float x, float y) {
        if (mode == MODE_MOVE) return;
        if (mode == MODE_DELETE) {
            int pi = pointAt(x, y);
            if (pi >= 0) {
                saveUndo();
                int idx = pi;
                for (int i = shapes.size() - 1; i >= 0; i--) {
                    boolean uses = false;
                    for (int id : shapes.get(i).p) if (id == idx) uses = true;
                    if (uses) shapes.remove(i);
                }
                pts.remove(idx);
                pending.clear();
                invalidate();
                return;
            }
            int si = shapeAt(x, y);
            if (si >= 0) {
                saveUndo();
                shapes.remove(si);
                invalidate();
            }
            return;
        }
        if (mode == MODE_POINT) {
            saveUndo();
            addPoint(x, y);
            invalidate();
            return;
        }
        if (mode == MODE_MIDPOINT) {
            int i = pointAt(x, y);
            if (i < 0) return;
            if (pending.isEmpty()) { pending.add(i); invalidate(); return; }
            int j = pending.get(0);
            if (j == i) return;
            saveUndo();
            Pt a = pts.get(j), b = pts.get(i);
            pts.add(new Pt(snap((a.x + b.x) / 2f), snap((a.y + b.y) / 2f), nameFor(nextName++)));
            pending.clear();
            invalidate();
            return;
        }
        if (mode == MODE_PARALLEL || mode == MODE_PERP) {
            if (refShape < 0) {
                int si = shapeAt(x, y);
                if (si >= 0) {
                    Shp sh = shapes.get(si);
                    if (sh.p.length >= 2) { refShape = si; invalidate(); }
                }
                return;
            }
            Shp ref = shapes.get(refShape);
            saveUndo();
            int a = ref.p[0], b = ref.p[1];
            int c = addPoint(x, y);
            shapes.add(new Shp(mode == MODE_PARALLEL ? PAR : PERP, a, b, c));
            refShape = -1;
            pending.clear();
            invalidate();
            return;
        }
        if (mode == MODE_TRIANGLE || mode == MODE_ANGLE) {
            saveUndo();
            int i = addPoint(x, y);
            pending.add(i);
            if (pending.size() == 3) {
                shapes.add(new Shp(mode == MODE_TRIANGLE ? POLY : ANGLE,
                        pending.get(0), pending.get(1), pending.get(2)));
                pending.clear();
            }
            invalidate();
            return;
        }
        // segment / line / ray / circle: tap-tap
        saveUndo();
        int i = addPoint(x, y);
        pending.add(i);
        if (pending.size() == 2) {
            shapes.add(new Shp(mode == MODE_SEGMENT ? SEG : mode == MODE_LINE ? LINE : mode == MODE_RAY ? RAY : CIRCLE,
                    pending.get(0), pending.get(1)));
            pending.clear();
        }
        invalidate();
    }
}
'''
s = s[:start] + new
io.open(P, "w", encoding="utf-8", newline="\n").write(s)
print("handleTap rewritten")
