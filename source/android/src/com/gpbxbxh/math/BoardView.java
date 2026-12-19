package com.gpbxbxh.math;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/** Geometry board v2: tap or drag to construct; points, segment, line, ray, circle, triangle, angle,
 *  midpoint, parallel, perpendicular, delete, move, pan, zoom, grid snap, measurements. */
public class BoardView extends View {
    public static final int MODE_POINT = 0;
    public static final int MODE_SEGMENT = 1;
    public static final int MODE_LINE = 2;
    public static final int MODE_RAY = 3;
    public static final int MODE_CIRCLE = 4;
    public static final int MODE_TRIANGLE = 5;
    public static final int MODE_ANGLE = 6;
    public static final int MODE_MIDPOINT = 7;
    public static final int MODE_PARALLEL = 8;
    public static final int MODE_PERP = 9;
    public static final int MODE_DELETE = 10;
    public static final int MODE_MOVE = 11;

    private static final int SEG = 0, LINE = 1, RAY = 2, CIRCLE = 3, POLY = 4, ANGLE = 5, PAR = 6, PERP = 7;

    private static class Pt {
        float x, y;
        String name;
        Pt(float x, float y, String n) { this.x = x; this.y = y; this.name = n; }
    }

    private static class Shp {
        int type;
        int[] p;
        Shp(int t, int... ids) { type = t; p = ids; }
    }

    private static class Snap {
        List<Pt> pts = new ArrayList<Pt>();
        List<Shp> shapes = new ArrayList<Shp>();
        int nextName, pendingDraw;
        float scale, ox, oy;
    }

    private final List<Pt> pts = new ArrayList<Pt>();
    private final List<Shp> shapes = new ArrayList<Shp>();
    private final List<Snap> undo = new ArrayList<Snap>();
    private final List<Snap> redo = new ArrayList<Snap>();
    private final List<Integer> pending = new ArrayList<Integer>();
    private int nextName = 0;

    private int mode = MODE_POINT;
    private float scale;
    private float ox, oy;
    private boolean snapGrid = true;
    private boolean greenTheme = false;
    private boolean showMeasure = true;

    private float downX, downY, curX, curY;
    private boolean pressing, moved, draggingPoint, panning, dragCreate, dragUndoSaved;
    private int dragIndex = -1;
    private int refShape = -1;

    private final Paint gridPaint = new Paint();
    private final Paint axisPaint = new Paint();
    private final Paint auxPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shapePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pointPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint measurePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint previewPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();

    public BoardView(Context context) {
        super(context);
        scale = Ui.dp(context, 48);
        gridPaint.setColor(0xFFE6EAF2);
        gridPaint.setStrokeWidth(1);
        axisPaint.setColor(0xFF9AA1AE);
        axisPaint.setStrokeWidth(Ui.dp(context, 1.4f));
        shapePaint.setColor(Ui.PRIMARY);
        shapePaint.setStrokeWidth(Ui.dp(context, 2.2f));
        shapePaint.setStyle(Paint.Style.STROKE);
        auxPaint.setColor(0xFF7B1FA2);
        auxPaint.setStrokeWidth(Ui.dp(context, 1.8f));
        auxPaint.setStyle(Paint.Style.STROKE);
        auxPaint.setPathEffect(new DashPathEffect(new float[]{Ui.dp(context, 7), Ui.dp(context, 5)}, 0));
        previewPaint.setColor(0x80555F71);
        previewPaint.setStrokeWidth(Ui.dp(context, 1.6f));
        previewPaint.setStyle(Paint.Style.STROKE);
        previewPaint.setPathEffect(new DashPathEffect(new float[]{Ui.dp(context, 6), Ui.dp(context, 5)}, 0));
        pointPaint.setColor(Ui.PRIMARY);
        pointPaint.setStyle(Paint.Style.FILL);
        dotPaint.setColor(Color.WHITE);
        dotPaint.setStyle(Paint.Style.FILL);
        labelPaint.setColor(Ui.ON_SURFACE);
        labelPaint.setTextSize(Ui.dp(context, 12));
        labelPaint.setTypeface(Typeface.DEFAULT_BOLD);
        measurePaint.setColor(Ui.ON_SURFACE_VARIANT);
        measurePaint.setTextSize(Ui.dp(context, 11));
    }

    public void setGreenTheme(boolean on) {
        greenTheme = on;
        applyTheme();
        invalidate();
    }

    private void applyTheme() {
        int main = greenTheme ? 0xFF2E7D32 : Ui.PRIMARY;
        int aux = greenTheme ? 0xFF1B5E20 : 0xFF7B1FA2;
        shapePaint.setColor(main);
        pointPaint.setColor(main);
        auxPaint.setColor(aux);
        previewPaint.setColor(greenTheme ? 0x80557A55 : 0x80555F71);
        measurePaint.setColor(greenTheme ? 0xFF2E7D32 : Ui.ON_SURFACE_VARIANT);
    }

    public void setMode(int m) {
        mode = m;
        pending.clear();
        refShape = -1;
        invalidate();
    }

    public int getMode() { return mode; }

    public void setSnapGrid(boolean on) { snapGrid = on; }
    public void toggleSnapGrid() { snapGrid = !snapGrid; }
    public boolean isSnapGrid() { return snapGrid; }

    public void zoomBy(float factor) {
        scale = Math.max(Ui.dp(getContext(), 18), Math.min(Ui.dp(getContext(), 140), scale * factor));
        invalidate();
    }

    public void clearAll() {
        saveUndo();
        pts.clear();
        shapes.clear();
        pending.clear();
        refShape = -1;
        nextName = 0;
        invalidate();
    }

    public void undo() {
        if (undo.isEmpty()) return;
        redo.add(snapshot());
        restore(undo.remove(undo.size() - 1));
        invalidate();
    }

    public void redo() {
        if (redo.isEmpty()) return;
        undo.add(snapshot());
        restore(redo.remove(redo.size() - 1));
        invalidate();
    }

    private Snap snapshot() {
        Snap s = new Snap();
        for (Pt p : pts) s.pts.add(new Pt(p.x, p.y, p.name));
        for (Shp sh : shapes) s.shapes.add(new Shp(sh.type, sh.p.clone()));
        s.nextName = nextName;
        s.scale = scale; s.ox = ox; s.oy = oy;
        return s;
    }

    private void restore(Snap s) {
        pts.clear(); pts.addAll(s.pts);
        shapes.clear(); shapes.addAll(s.shapes);
        nextName = s.nextName;
        scale = s.scale; ox = s.ox; oy = s.oy;
        pending.clear();
        refShape = -1;
    }

    private void saveUndo() {
        undo.add(snapshot());
        if (undo.size() > 80) undo.remove(0);
        redo.clear();
    }

    private String nameFor(int i) {
        char c = (char) ('A' + (i % 26));
        int round = i / 26;
        return round == 0 ? String.valueOf(c) : String.valueOf(c) + round;
    }

    private float sx(float x) { return ox + x * scale; }
    private float sy(float y) { return oy - y * scale; }
    private float wx(float x) { return (x - ox) / scale; }
    private float wy(float y) { return (oy - y) / scale; }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        ox = w / 2f;
        oy = h / 2f;
    }

    private float length(Pt a, Pt b) {
        return (float) Math.sqrt((a.x - b.x) * (a.x - b.x) + (a.y - b.y) * (a.y - b.y));
    }

    private float angleAt(Pt v, Pt a, Pt b) {
        double a1 = Math.atan2(a.y - v.y, a.x - v.x);
        double a2 = Math.atan2(b.y - v.y, b.x - v.x);
        double d = Math.abs(a1 - a2);
        if (d > Math.PI) d = 2 * Math.PI - d;
        return (float) Math.toDegrees(d);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth(), h = getHeight();
        float step = scale;
        for (float x = ox % step; x < w; x += step) canvas.drawLine(x, 0, x, h, gridPaint);
        for (float y = oy % step; y < h; y += step) canvas.drawLine(0, y, w, y, gridPaint);
        canvas.drawLine(0, oy, w, oy, axisPaint);
        canvas.drawLine(ox, 0, ox, h, axisPaint);

        for (Shp sh : shapes) drawShape(canvas, sh, shapePaint);

        // preview while dragging or after first tap
        if (pressing && dragCreate) {
            drawPreview(canvas);
        } else if (!pending.isEmpty() && pressing) {
            drawPreview(canvas);
        }
        for (int pi : pending) {
            if (pi >= 0 && pi < pts.size()) {
                Pt p = pts.get(pi);
                canvas.drawCircle(sx(p.x), sy(p.y), Ui.dp(getContext(), 9), pointPaint);
            }
        }
        if (mode == MODE_DELETE) {
            Paint del = new Paint(Paint.ANTI_ALIAS_FLAG);
            del.setStyle(Paint.Style.STROKE);
            del.setColor(0x88BA1A1A);
            del.setStrokeWidth(Ui.dp(getContext(), 1.5f));
            for (int i = 0; i < pts.size(); i++) {
                canvas.drawCircle(sx(pts.get(i).x), sy(pts.get(i).y), Ui.dp(getContext(), 13), del);
            }
        }

        for (int i = 0; i < pts.size(); i++) {
            Pt p = pts.get(i);
            canvas.drawCircle(sx(p.x), sy(p.y), Ui.dp(getContext(), 5.5f), pointPaint);
            canvas.drawCircle(sx(p.x), sy(p.y), Ui.dp(getContext(), 2.4f), dotPaint);
            canvas.drawText(p.name, sx(p.x) + Ui.dp(getContext(), 8), sy(p.y) - Ui.dp(getContext(), 8), labelPaint);
        }

        if (pts.isEmpty() && shapes.isEmpty()) {
            Paint hint = new Paint(Paint.ANTI_ALIAS_FLAG);
            hint.setColor(Ui.ON_SURFACE_VARIANT);
            hint.setTextSize(Ui.dp(getContext(), 14));
            hint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText("点按或拖动画图：点 / 线段 / 直线 / 圆 / 三角形…", w / 2f, h / 2f - Ui.dp(getContext(), 40), hint);
            canvas.drawText("选「移动」可拖动顶点、拖动空白处平移画布", w / 2f, h / 2f - Ui.dp(getContext(), 14), hint);
        }
    }

    private void drawPreview(Canvas canvas) {
        if (mode == MODE_SEGMENT || mode == MODE_LINE || mode == MODE_RAY) {
            Pt a = pending.isEmpty() ? new Pt(wx(downX), wy(downY), "") : pts.get(pending.get(pending.size() - 1));
            Pt b = new Pt(wx(curX), wy(curY), "");
            if (mode == MODE_SEGMENT) canvas.drawLine(sx(a.x), sy(a.y), sx(b.x), sy(b.y), previewPaint);
            else drawInfinite(canvas, a, b, mode == MODE_RAY, previewPaint);
        } else if (mode == MODE_CIRCLE) {
            Pt a = pending.isEmpty() ? new Pt(wx(downX), wy(downY), "") : pts.get(pending.get(pending.size() - 1));
            Pt b = new Pt(wx(curX), wy(curY), "");
            canvas.drawCircle(sx(a.x), sy(a.y), length(a, b) * scale, previewPaint);
        } else if (mode == MODE_ANGLE && pending.size() == 2) {
            Pt a = pts.get(pending.get(0));
            Pt v = pts.get(pending.get(1));
            Pt b = new Pt(wx(curX), wy(curY), "");
            canvas.drawLine(sx(v.x), sy(v.y), sx(a.x), sy(a.y), previewPaint);
            canvas.drawLine(sx(v.x), sy(v.y), sx(b.x), sy(b.y), previewPaint);
        }
    }

    private void drawInfinite(Canvas canvas, Pt a, Pt b, boolean ray, Paint paint) {
        double dx = b.x - a.x, dy = b.y - a.y;
        double len = Math.sqrt(dx * dx + dy * dy);
        if (len < 1e-6) return;
        float k = 1000f * scale / (float) len;
        if (ray) {
            canvas.drawLine(sx(a.x), sy(a.y), sx(a.x) + (float) dx * k, sy(a.y) - (float) dy * k, paint);
        } else {
            canvas.drawLine(sx(a.x) - (float) dx * k, sy(a.y) + (float) dy * k,
                    sx(a.x) + (float) dx * k, sy(a.y) - (float) dy * k, paint);
        }
    }

    private void drawShape(Canvas canvas, Shp sh, Paint paint) {
        if (sh.p == null) return;
        for (int id : sh.p) if (id < 0 || id >= pts.size()) return;
        switch (sh.type) {
            case SEG: {
                Pt a = pts.get(sh.p[0]), b = pts.get(sh.p[1]);
                canvas.drawLine(sx(a.x), sy(a.y), sx(b.x), sy(b.y), paint);
                if (showMeasure) {
                    canvas.drawText(String.format("%.2f", length(a, b)),
                            (sx(a.x) + sx(b.x)) / 2f, (sy(a.y) + sy(b.y)) / 2f - Ui.dp(getContext(), 4), measurePaint);
                }
                break;
            }
            case LINE:
            case RAY: {
                Pt a = pts.get(sh.p[0]), b = pts.get(sh.p[1]);
                drawInfinite(canvas, a, b, sh.type == RAY, paint);
                break;
            }
            case CIRCLE: {
                Pt a = pts.get(sh.p[0]), b = pts.get(sh.p[1]);
                float r = length(a, b) * scale;
                canvas.drawCircle(sx(a.x), sy(a.y), r, paint);
                if (showMeasure) {
                    canvas.drawText(String.format("r=%.2f", length(a, b)), sx(a.x), sy(a.y) - r - Ui.dp(getContext(), 6), measurePaint);
                }
                break;
            }
            case POLY: {
                path.reset();
                for (int i = 0; i < sh.p.length; i++) {
                    Pt p = pts.get(sh.p[i]);
                    if (i == 0) path.moveTo(sx(p.x), sy(p.y));
                    else path.lineTo(sx(p.x), sy(p.y));
                }
                path.close();
                canvas.drawPath(path, paint);
                if (showMeasure) {
                    float area = 0;
                    for (int i = 0; i < sh.p.length; i++) {
                        Pt a = pts.get(sh.p[i]), b = pts.get(sh.p[(i + 1) % sh.p.length]);
                        area += a.x * b.y - b.x * a.y;
                    }
                    area = Math.abs(area) / 2f;
                    float cx = 0, cy = 0;
                    for (int id : sh.p) { cx += pts.get(id).x; cy += pts.get(id).y; }
                    cx /= sh.p.length; cy /= sh.p.length;
                    canvas.drawText(String.format("S=%.2f", area), sx(cx), sy(cy), measurePaint);
                }
                break;
            }
            case ANGLE: {
                Pt a = pts.get(sh.p[0]), v = pts.get(sh.p[1]), b = pts.get(sh.p[2]);
                canvas.drawLine(sx(v.x), sy(v.y), sx(a.x), sy(a.y), paint);
                canvas.drawLine(sx(v.x), sy(v.y), sx(b.x), sy(b.y), paint);
                float deg = angleAt(v, a, b);
                float rr = Ui.dp(getContext(), 22);
                double a1 = Math.atan2(a.y - v.y, a.x - v.x);
                double a2 = Math.atan2(b.y - v.y, b.x - v.x);
                double diff = a2 - a1;
                while (diff > Math.PI) diff -= 2 * Math.PI;
                while (diff < -Math.PI) diff += 2 * Math.PI;
                canvas.drawArc(sx(v.x) - rr, sy(v.y) - rr, sx(v.x) + rr, sy(v.y) + rr,
                        (float) Math.toDegrees(a1), (float) Math.toDegrees(diff), false, paint);
                canvas.drawText(String.format("%.1f°", deg), sx(v.x) + rr, sy(v.y) - rr, measurePaint);
                break;
            }
            case PAR:
            case PERP: {
                Pt a = pts.get(sh.p[0]), b = pts.get(sh.p[1]), c = pts.get(sh.p[2]);
                float dx, dy;
                if (sh.type == PAR) { dx = b.x - a.x; dy = b.y - a.y; }
                else { dx = -(b.y - a.y); dy = b.x - a.x; }
                float len = (float) Math.sqrt(dx * dx + dy * dy);
                if (len < 1e-6) break;
                float k = 1000f * scale / len;
                canvas.drawLine(sx(c.x) - dx * k, sy(c.y) + dy * k, sx(c.x) + dx * k, sy(c.y) - dy * k, auxPaint);
                break;
            }
        }
    }

    private int cross(Pt v, Pt a, Pt b) {
        double x1 = a.x - v.x, y1 = a.y - v.y, x2 = b.x - v.x, y2 = b.y - v.y;
        return (int) Math.signum(x1 * y2 - y1 * x2);
    }

    private int pointAt(float x, float y) {
        int best = -1;
        float bestD = Ui.dp(getContext(), 26);
        for (int i = 0; i < pts.size(); i++) {
            Pt p = pts.get(i);
            float d = (float) Math.sqrt((sx(p.x) - x) * (sx(p.x) - x) + (sy(p.y) - y) * (sy(p.y) - y));
            if (d < bestD) { bestD = d; best = i; }
        }
        return best;
    }

    private int shapeAt(float x, float y) {
        for (int i = shapes.size() - 1; i >= 0; i--) {
            Shp sh = shapes.get(i);
            for (int id : sh.p) if (id < 0 || id >= pts.size()) { sh = null; break; }
            if (sh == null) continue;
            switch (sh.type) {
                case SEG: {
                    Pt a = pts.get(sh.p[0]), b = pts.get(sh.p[1]);
                    if (distToSeg(x, y, sx(a.x), sy(a.y), sx(b.x), sy(b.y)) < Ui.dp(getContext(), 16)) return i;
                    break;
                }
                case LINE:
                case RAY:
                case PAR:
                case PERP: {
                    Pt a = pts.get(sh.p[0]), b = pts.get(sh.p[1]);
                    if (sh.type == PAR || sh.type == PERP) {
                        Pt p = pts.get(sh.p[2]);
                        float dx = b.x - a.x, dy = b.y - a.y;
                        if (sh.type == PERP) { dx = -(b.y - a.y); dy = b.x - a.x; }
                        float l = (float) Math.sqrt(dx * dx + dy * dy);
                        if (l > 1e-6) {
                            float d = Math.abs((x - sx(p.x)) * dy + (y - sy(p.y)) * dx) / (l * scale);
                            if (d < Ui.dp(getContext(), 16)) return i;
                        }
                    } else {
                        if (distToLine(x, y, sx(a.x), sy(a.y), sx(b.x), sy(b.y)) < Ui.dp(getContext(), 16)) return i;
                    }
                    break;
                }
                case CIRCLE: {
                    Pt a = pts.get(sh.p[0]), b = pts.get(sh.p[1]);
                    float d = Math.abs((float) Math.sqrt((sx(a.x) - x) * (sx(a.x) - x) + (sy(a.y) - y) * (sy(a.y) - y)) - length(a, b) * scale);
                    if (d < Ui.dp(getContext(), 16)) return i;
                    break;
                }
                case POLY: {
                    for (int j = 0; j < sh.p.length; j++) {
                        Pt a = pts.get(sh.p[j]), b = pts.get(sh.p[(j + 1) % sh.p.length]);
                        if (distToSeg(x, y, sx(a.x), sy(a.y), sx(b.x), sy(b.y)) < Ui.dp(getContext(), 16)) return i;
                    }
                    break;
                }
                case ANGLE: {
                    Pt a = pts.get(sh.p[0]), v = pts.get(sh.p[1]), b = pts.get(sh.p[2]);
                    if (distToSeg(x, y, sx(v.x), sy(v.y), sx(a.x), sy(a.y)) < Ui.dp(getContext(), 16)
                            || distToSeg(x, y, sx(v.x), sy(v.y), sx(b.x), sy(b.y)) < Ui.dp(getContext(), 16)) return i;
                    break;
                }
            }
        }
        return -1;
    }

    private float distToSeg(float px, float py, float ax, float ay, float bx, float by) {
        float dx = bx - ax, dy = by - ay;
        float l2 = dx * dx + dy * dy;
        if (l2 == 0) return (float) Math.sqrt((px - ax) * (px - ax) + (py - ay) * (py - ay));
        float t = ((px - ax) * dx + (py - ay) * dy) / l2;
        t = Math.max(0, Math.min(1, t));
        float cx = ax + t * dx, cy = ay + t * dy;
        return (float) Math.sqrt((px - cx) * (px - cx) + (py - cy) * (py - cy));
    }

    private float distToLine(float px, float py, float ax, float ay, float bx, float by) {
        float dx = bx - ax, dy = by - ay;
        float l = (float) Math.sqrt(dx * dx + dy * dy);
        if (l == 0) return 99999;
        return Math.abs((px - ax) * dy - (py - ay) * dx) / l;
    }

    private float snap(float v) {
        if (!snapGrid) return v;
        return Math.round(v * 2f) / 2f;
    }

    private int addPoint(float px, float py) {
        float x = snap(wx(px)), y = snap(wy(py));
        int existing = pointAt(px, py);
        if (existing >= 0) return existing;
        pts.add(new Pt(x, y, nameFor(nextName++)));
        return pts.size() - 1;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        float x = e.getX(), y = e.getY();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = curX = x; downY = curY = y;
                pressing = true; moved = false; draggingPoint = false; panning = false; dragCreate = false;
                dragUndoSaved = false;
                if (mode == MODE_MOVE) {
                    int hit = pointAt(x, y);
                    if (hit >= 0) { draggingPoint = true; dragIndex = hit; }
                }
                return true;
            case MotionEvent.ACTION_MOVE:
                curX = x; curY = y;
                if (!moved && (Math.abs(x - downX) > Ui.dp(getContext(), 8) || Math.abs(y - downY) > Ui.dp(getContext(), 8))) {
                    moved = true;
                    if (mode == MODE_MOVE && !draggingPoint) panning = true;
                    if (mode == MODE_SEGMENT || mode == MODE_LINE || mode == MODE_RAY || mode == MODE_CIRCLE) dragCreate = true;
                }
                if (draggingPoint && dragIndex >= 0) {
                    if (!dragUndoSaved) { saveUndo(); dragUndoSaved = true; }
                    Pt p = pts.get(dragIndex);
                    p.x = snap(wx(x)); p.y = snap(wy(y));
                } else if (panning) {
                    ox += x - downX; oy += y - downY;
                    downX = x; downY = y;
                }
                if (draggingPoint || panning || dragCreate) invalidate();
                return true;
            case MotionEvent.ACTION_UP:
                pressing = false;
                if (draggingPoint) {
                    draggingPoint = false;
                } else if (panning) {
                    panning = false;
                } else if (dragCreate && moved) {
                    createByDrag(downX, downY, x, y);
                } else if (!moved) {
                    handleTap(x, y);
                }
                dragCreate = false;
                pendingPreviewsOff();
                invalidate();
                return true;
            case MotionEvent.ACTION_CANCEL:
                pressing = false; dragCreate = false; draggingPoint = false; panning = false;
                invalidate();
                return true;
        }
        return super.onTouchEvent(e);
    }

    private void pendingPreviewsOff() { }

    private void createByDrag(float x1, float y1, float x2, float y2) {
        if (!(mode == MODE_SEGMENT || mode == MODE_LINE || mode == MODE_RAY || mode == MODE_CIRCLE)) return;
        saveUndo();
        int a;
        if (!pending.isEmpty()) a = pending.get(0);
        else a = addPoint(x1, y1);
        float x = snap(wx(x2)), y = snap(wy(y2));
        pts.add(new Pt(x, y, nameFor(nextName++)));
        int b = pts.size() - 1;
        shapes.add(new Shp(mode == MODE_SEGMENT ? SEG : mode == MODE_LINE ? LINE : mode == MODE_RAY ? RAY : CIRCLE, a, b));
        pending.clear();
        refShape = -1;
    }

    private void handleTap(float x, float y) {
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
            int existed = pointAt(x, y);
            if (existed >= 0 && pending.contains(existed)) return;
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
        int existed = pointAt(x, y);
        if (!pending.isEmpty() && pending.get(0) == existed) return;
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
