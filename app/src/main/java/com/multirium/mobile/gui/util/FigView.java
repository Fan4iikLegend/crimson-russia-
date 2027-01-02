package com.multirium.mobile.gui.util;

import android.content.Context;
import android.graphics.*;
import android.view.MotionEvent;
import android.view.View;
import org.json.*;
import java.io.*;
import java.util.*;

/** Рисует экран по данным из Figma (assets/fig) с одинаковым масштабом по осям. */
public final class FigView extends View {
    public static final int CRIMSON = 0xFFDC143C;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final ArrayList<JSONObject> ops = new ArrayList<>();
    private final ArrayList<Path> paths = new ArrayList<>();
    private final Map<String, RectF> boxes = new LinkedHashMap<>();
    private final Map<String, String> texts = new HashMap<>();
    private final Map<String, Float> values = new HashMap<>();
    private final Map<String, Integer> tints = new HashMap<>();
    private final Map<String, Runnable> down = new HashMap<>(), up = new HashMap<>(), click = new HashMap<>();
    private final Map<String, Bitmap> images = new HashMap<>();
    private float designW, designH;
    private String pressed;

    public FigView(Context context, String screen) {
        super(context);
        try {
            JSONObject root = new JSONObject(read(context, "fig/" + screen + ".json"));
            designW = (float) root.getDouble("w");
            designH = (float) root.getDouble("h");
            JSONArray list = root.getJSONArray("ops");
            for (int i = 0; i < list.length(); i++) {
                JSONObject op = list.getJSONObject(i);
                // круг миникарты рисует игра под нами
                if (op.optString("g").equals("все что с мапой") && op.optString("n").equals("Ellipse 3")) continue;
                ops.add(op);
                paths.add(op.optString("t").equals("path") ? path(op.getJSONArray("d")) : null);
                if (op.has("f") && !images.containsKey(op.getString("f"))) {
                    try (InputStream in = context.getAssets().open("fig/" + op.getString("f") + ".png")) {
                        images.put(op.getString("f"), BitmapFactory.decodeStream(in));
                    }
                }
            }
            JSONObject all = root.getJSONObject("boxes");
            for (Iterator<String> it = all.keys(); it.hasNext(); ) {
                String key = it.next();
                JSONArray b = all.getJSONArray(key);
                boxes.put(key, new RectF((float) b.getDouble(0), (float) b.getDouble(1), (float) b.getDouble(2), (float) b.getDouble(3)));
            }
        } catch (IOException | JSONException e) {
            android.util.Log.e("FigView", screen, e);
        }
    }

    private static String read(Context c, String name) throws IOException {
        try (InputStream in = c.getAssets().open(name); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buf = new byte[8192];
            for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
            return out.toString("UTF-8");
        }
    }

    private static Path path(JSONArray d) throws JSONException {
        Path p = new Path();
        float[] v = new float[6];
        for (int i = 0; i < d.length(); ) {
            int c = d.getInt(i++), n = c == 0 ? 0 : c == 3 ? 4 : c == 4 ? 6 : 2;
            for (int k = 0; k < n; k++) v[k] = (float) d.getDouble(i++);
            if (c == 0) p.close();
            else if (c == 1) p.moveTo(v[0], v[1]);
            else if (c == 2) p.lineTo(v[0], v[1]);
            else if (c == 3) p.quadTo(v[0], v[1], v[2], v[3]);
            else p.cubicTo(v[0], v[1], v[2], v[3], v[4], v[5]);
        }
        return p;
    }

    public void setText(String key, String value) {
        if (!value.equals(texts.put(key, value))) invalidate();
    }
    public void setValue(String group, float value) {
        value = Math.max(0f, Math.min(1f, value));
        Float old = values.put(group, value);
        if (old == null || old != value) invalidate();
    }
    /** 0 - вернуть цвет из макета. */
    public void setTint(String group, int color) {
        Integer old = color == 0 ? tints.remove(group) : tints.put(group, color);
        if (color == 0 ? old != null : old == null || old != color) invalidate();
    }
    public void onClick(String group, Runnable action) { click.put(group, action); }
    public void onHold(String group, Runnable press, Runnable release) { down.put(group, press); up.put(group, release); }

    /** Крупнее макета: элементы прижаты к краям, поэтому масштаб считаем от "полезной" высоты. */
    private float scale() {
        boolean hud = designW < 2000;
        return Math.min(getWidth() / (hud ? designW : 2200f), getHeight() / (hud ? 640f : 1000f));
    }

    /** Смещение группы: края прижимаются к краям экрана, середина к центру. */
    private float[] offset(String group) {
        RectF b = boxes.get(group);
        float s = scale(), w = getWidth() - designW * s, h = getHeight() - designH * s;
        if (b == null || designW >= 2000) return new float[]{w / 2, h}; // спидометр весь по центру
        float fx = b.centerX() < designW * .3f ? 0 : b.centerX() > designW * .7f ? 1 : .5f;
        float fy = b.centerY() < designH * .4f ? 0 : b.centerY() > designH * .6f ? 1 : .5f;
        return new float[]{w * fx, h * fy};
    }

    public RectF screenRect(String group) {
        RectF b = boxes.get(group);
        if (b == null) return new RectF();
        float s = scale();
        float[] o = offset(group);
        return new RectF(o[0] + b.left * s, o[1] + b.top * s, o[0] + b.right * s, o[1] + b.bottom * s);
    }

    private static int color(JSONArray c) { return Color.argb(c.optInt(3), c.optInt(0), c.optInt(1), c.optInt(2)); }

    private static int theme(int color) { // жёлтый акцент макета -> алый
        float[] hsv = new float[3];
        Color.colorToHSV(color, hsv);
        if (hsv[1] < .45f || hsv[0] < 35 || hsv[0] > 62) return color;
        return (color & 0xFF000000) | (CRIMSON & 0x00FFFFFF);
    }

    @Override protected void onDraw(Canvas canvas) {
        if (getWidth() == 0 || designW == 0) return;
        float s = scale();
        for (int i = 0; i < ops.size(); i++) {
            JSONObject op = ops.get(i);
            String group = op.optString("g"), type = op.optString("t"), name = op.optString("n");
            float[] o = offset(group);
            canvas.save();
            canvas.translate(o[0], o[1]);
            canvas.scale(s, s);
            paint.setShader(null);
            paint.setStyle(Paint.Style.FILL);
            int fill = op.has("c") ? theme(color(op.optJSONArray("c"))) : Color.WHITE;
            Integer tint = tints.get(group);
            if (tint != null && (type.equals("path") || type.equals("img"))) fill = (fill & 0xFF000000) | (tint & 0x00FFFFFF);
            paint.setColor(fill);
            float x = (float) op.optDouble("x"), y = (float) op.optDouble("y"), w = (float) op.optDouble("w"), h = (float) op.optDouble("h");
            if (type.equals("path")) {
                if (op.has("rad")) {
                    JSONArray r = op.optJSONArray("rad"), cs = op.optJSONArray("cs"), ps = op.optJSONArray("ps");
                    int[] colors = new int[cs.length()];
                    float[] stops = new float[cs.length()];
                    for (int k = 0; k < colors.length; k++) { colors[k] = color(cs.optJSONArray(k)); stops[k] = (float) ps.optDouble(k); }
                    paint.setColor(Color.BLACK);
                    paint.setShader(new RadialGradient((float) r.optDouble(0), (float) r.optDouble(1), (float) r.optDouble(2), colors, stops, Shader.TileMode.CLAMP));
                }
                Float level = values.get(group);
                // у шкал топлива и прочности заливка обрезается по значению
                if (level != null && group.contains("прогресс") && (name.equals("Vector 3") || name.equals("Vector 2"))) {
                    RectF b = new RectF();
                    paths.get(i).computeBounds(b, true);
                    int base = paint.getColor();
                    paint.setColor(0x55FFFFFF);
                    canvas.drawPath(paths.get(i), paint);
                    paint.setColor(level < .2f ? CRIMSON : base);
                    canvas.clipRect(b.left, b.top, b.left + b.width() * level, b.bottom);
                }
                canvas.drawPath(paths.get(i), paint);
            } else if (type.equals("ring")) {
                float inner = (float) op.optDouble("inner"), thick = w / 2 * (1 - inner);
                Float level = values.get(group);
                if (thick > 0 && inner > 0) {
                    float start = (float) Math.toDegrees(op.optDouble("a0"));
                    float sweep = (float) Math.toDegrees(op.optDouble("a1") - op.optDouble("a0"));
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(thick);
                    RectF oval = new RectF(x + thick / 2, y + thick / 2, x + w - thick / 2, y + h - thick / 2);
                    if (name.equals("Ellipse 1")) level = null; // фон кольца
                    canvas.drawArc(oval, start, level == null ? sweep : sweep * level, false, paint);
                } else canvas.drawOval(x, y, x + w, y + h, paint);
            } else if (type.equals("img")) {
                Bitmap bitmap = images.get(op.optString("f"));
                if (bitmap != null) {
                    paint.setColor(Color.BLACK);
                    paint.setAlpha(op.optInt("o", 255));
                    if (tint != null) paint.setColorFilter(new PorterDuffColorFilter(tint, PorterDuff.Mode.SRC_IN));
                    canvas.drawBitmap(bitmap, null, new RectF(x, y, x + w, y + h), paint);
                    paint.setColorFilter(null);
                }
            } else {
                String value = texts.get(name);
                if (value == null) value = op.optString("s");
                float size = (float) op.optDouble("size");
                paint.setTextSize(size);
                String align = op.optString("a");
                // деньги растут влево, чтобы не наезжать на знак рубля
                if (group.equals("баланс")) { paint.setTextAlign(Paint.Align.RIGHT); x += w; }
                else if (align.equals("CENTER")) { paint.setTextAlign(Paint.Align.CENTER); x += w / 2; }
                else paint.setTextAlign(Paint.Align.LEFT);
                canvas.drawText(value, x, y + h / 2 + size * .36f, paint);
            }
            canvas.restore();
        }
    }

    private String hit(float x, float y) {
        for (String group : boxes.keySet())
            if ((click.containsKey(group) || down.containsKey(group)) && screenRect(group).contains(x, y)) return group;
        return null;
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                pressed = hit(e.getX(), e.getY());
                if (pressed == null) return false; // касание уходит в игру
                if (down.containsKey(pressed)) down.get(pressed).run();
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (pressed != null) {
                    if (up.containsKey(pressed)) up.get(pressed).run();
                    if (e.getActionMasked() == MotionEvent.ACTION_UP && click.containsKey(pressed) && screenRect(pressed).contains(e.getX(), e.getY()))
                        click.get(pressed).run();
                }
                pressed = null;
                return true;
            default:
                return true;
        }
    }
}
