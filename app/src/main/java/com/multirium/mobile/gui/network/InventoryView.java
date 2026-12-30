package com.multirium.mobile.gui.network;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import com.multirium.mobile.R;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Full-screen inventory with a large item grid, equipment slots and a persistent detail panel. */
public final class InventoryView extends View {
    public interface Listener {
        void action(int action, int slot, int dest, int count);
        void closeRequested();
    }

    private static final int WHITE = 0xFFFFFFFF;
    private static final int TEXT = 0xFFD7DCE5;
    private static final int ACCENT = 0xFFE93B4D;
    private static final int PANEL = 0xF0191C23;
    private static final int CELL = 0xFF252932;
    private static final int CELL_EMPTY = 0xFF20242C;
    private static final float DESIGN_W = 1280f;
    private static final float DESIGN_H = 720f;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Map<Integer, Bitmap> images = new HashMap<>();
    private final int[][] slots = new int[30][3];
    private final Item[] catalog = new Item[25];
    private final Typeface bold;
    private final Typeface body;
    private final Typeface header;
    private float scale = 1f;
    private float offsetX;
    private float offsetY;
    private float downX;
    private float downY;
    private int downSlot = -1;
    private int selected = -1;
    private int modal;
    private int amount = 1;
    private int health = 100;
    private int armor;
    private int hunger;
    private int skin;
    private int weight;
    private Listener listener;

    private static final class Item {
        String name;
        String description;
        String icon;
        int grams;
        int price;
    }

    public InventoryView(Context context) {
        this(context, null);
    }

    public InventoryView(Context context, AttributeSet attrs) {
        super(context, attrs);
        setFocusable(true);
        setClickable(true);
        ModelPreview.prepare(context);
        bold = getResources().getFont(R.font.montserrat_bold);
        body = getResources().getFont(R.font.montserrat_medium);
        header = getResources().getFont(R.font.akrobat_extra_bold);
        loadCatalog(context);
    }

    private void loadCatalog(Context context) {
        try (InputStream input = context.getAssets().open("axiom_inventory.json");
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            int count;
            while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
            JSONArray items = new JSONObject(output.toString("UTF-8")).getJSONArray("items");
            for (int i = 0; i < items.length(); i++) {
                JSONObject json = items.getJSONObject(i);
                int id = json.getInt("id");
                if (id < 1 || id >= catalog.length) continue;
                Item item = new Item();
                item.name = json.getString("name");
                item.description = json.getString("description");
                item.icon = json.getString("icon");
                item.grams = json.getInt("grams");
                item.price = json.getInt("price");
                catalog[id] = item;
                cacheIcon(item.icon);
            }
        } catch (Exception error) {
            android.util.Log.e("AXIOMInventory", "Could not load item catalog", error);
        }
    }

    private void cacheIcon(String name) {
        int id = getResources().getIdentifier(name, "drawable", getContext().getPackageName());
        if (id != 0 && !images.containsKey(id)) images.put(id, BitmapFactory.decodeResource(getResources(), id));
    }

    public void setListener(Listener value) {
        listener = value;
    }

    public boolean snapshot(JSONObject json) {
        JSONArray items = json.optJSONArray("items");
        if (items == null || items.length() != slots.length) return false;
        int[][] next = new int[slots.length][3];
        for (int i = 0; i < slots.length; i++) {
            JSONArray entry = items.optJSONArray(i);
            if (entry == null || entry.length() != 3) return false;
            int id = entry.optInt(0, -1);
            int count = entry.optInt(1, -1);
            if (id < 0 || id >= catalog.length || count < 0 || count > 20
                    || (id != 0 && (count == 0 || catalog[id] == null))) return false;
            next[i][0] = id;
            next[i][1] = count;
            next[i][2] = entry.optInt(2);
        }
        boolean selectedChanged = selected >= 0 && !Arrays.equals(slots[selected], next[selected]);
        for (int i = 0; i < slots.length; i++) System.arraycopy(next[i], 0, slots[i], 0, 3);
        if (selectedChanged) {
            modal = 0;
            if (slots[selected][0] == 0) selected = -1;
        }
        health = json.optInt("hp", 100);
        armor = json.optInt("armor");
        hunger = json.optInt("hunger");
        skin = json.optInt("skin");
        weight = json.optInt("weight");
        invalidate();
        return true;
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        scale = Math.min(getWidth() / DESIGN_W, getHeight() / DESIGN_H);
        if (scale <= 0f) return;
        offsetX = (getWidth() - DESIGN_W * scale) / 2f;
        offsetY = (getHeight() - DESIGN_H * scale) / 2f;
        canvas.drawColor(0xD90B0D12);
        canvas.save();
        canvas.translate(offsetX, offsetY);
        canvas.scale(scale, scale);

        drawBackground(canvas);
        drawHeader(canvas);
        drawCharacter(canvas);
        drawGrid(canvas);
        drawDetails(canvas);
        if (modal != 0 && selected >= 0 && slots[selected][0] != 0) drawModal(canvas);

        canvas.restore();
    }

    private void drawBackground(Canvas canvas) {
        rect(canvas, 12, 12, 1256, 696, 20, 0xFF11141A);
        rect(canvas, 20, 20, 1240, 680, 16, PANEL);
        rect(canvas, 20, 82, 1240, 2, 1, 0xFF343943);
        rect(canvas, 310, 96, 2, 584, 1, 0xFF343943);
        rect(canvas, 946, 96, 2, 584, 1, 0xFF343943);
        rect(canvas, 27, 96, 270, 584, 14, 0xFF20242C);
        rect(canvas, 320, 96, 616, 584, 14, 0xFF171A20);
        rect(canvas, 956, 96, 292, 584, 14, 0xFF20242C);
    }

    private void drawHeader(Canvas canvas) {
        txt(canvas, "ИНВЕНТАРЬ", 44, 61, 29, WHITE, header, Paint.Align.LEFT);
        txt(canvas, "ПЕРСОНАЖ", 328, 61, 18, TEXT, bold, Paint.Align.LEFT);
        txt(canvas, String.format(Locale.US, "%.2f / 50.00 кг", weight / 1000f),
                1184, 59, 17, TEXT, bold, Paint.Align.RIGHT);
        rect(canvas, 1081, 44, 103, 5, 2, 0xFF353943);
        rect(canvas, 1081, 44, Math.min(103, Math.max(0, weight / 50000f * 103)), 5, 2, ACCENT);
        button(canvas, "×", 1190, 30, 32, 32, 0xFF2D323C);
    }

    private void drawCharacter(Canvas canvas) {
        stat(canvas, "ЗДОРОВЬЕ", health, 114, 0xFFE85461);
        stat(canvas, "БРОНЯ", armor, 144, 0xFF7B91C7);
        stat(canvas, "СЫТОСТЬ", hunger, 174, 0xFFE6A949);

        Bitmap preview = ModelPreview.get(skin, 0, 35);
        if (preview != null) {
            paint.setColor(WHITE);
            canvas.drawBitmap(preview, null, new RectF(81, 192, 242, 425), paint);
        } else {
            txt(canvas, "ПЕРСОНАЖ", 162, 306, 16, TEXT, body, Paint.Align.CENTER);
            if (ModelPreview.request(skin, 0, 35)) postInvalidateDelayed(500);
        }

        txt(canvas, "ЭКИПИРОВКА", 43, 456, 17, TEXT, header, Paint.Align.LEFT);
        String[] labels = {"СИМ", "ТЕЛЕФОН", "СКИН", "АКСЕССУАР", "СЛОТ 5", "СЛОТ 6"};
        for (int i = 0; i < 6; i++) {
            float x = 40 + (i % 2) * 128;
            float y = 470 + (i / 2) * 63;
            drawSlot(canvas, i + 24, x, y, 118, 56, labels[i]);
        }
    }

    private void stat(Canvas canvas, String label, int value, float y, int color) {
        rect(canvas, 40, y - 15, 7, 20, 3, color);
        txt(canvas, label, 58, y, 12, TEXT, bold, Paint.Align.LEFT);
        txt(canvas, Integer.toString(value), 275, y, 14, WHITE, bold, Paint.Align.RIGHT);
    }

    private void drawGrid(Canvas canvas) {
        txt(canvas, "ПРЕДМЕТЫ", 340, 125, 17, TEXT, header, Paint.Align.LEFT);
        txt(canvas, "Перетащите предмет в слот экипировки", 918, 125, 12, 0xFF8F97A4, body, Paint.Align.RIGHT);
        for (int i = 0; i < 24; i++) {
            int col = i % 6;
            int row = i / 6;
            drawSlot(canvas, i, 337 + col * 98, 143 + row * 130, 90, 120, null);
        }
    }

    private void drawSlot(Canvas canvas, int index, float x, float y, float width, float height, String emptyLabel) {
        int itemId = slots[index][0];
        rect(canvas, x, y, width, height, 9, itemId == 0 ? CELL_EMPTY : CELL);
        if (index == selected) {
            border(canvas, x, y, width, height, 9, ACCENT, 2.5f);
        } else {
            border(canvas, x, y, width, height, 9, 0xFF353B46, 1f);
        }
        if (itemId == 0 || catalog[itemId] == null) {
            if (emptyLabel != null) {
                txt(canvas, emptyLabel, x + width / 2f, y + height - 9, 9, 0xFF7F8793, bold, Paint.Align.CENTER);
            } else {
                txt(canvas, "—", x + width / 2f, y + height / 2f + 5, 19, 0xFF59616D, body, Paint.Align.CENTER);
            }
            return;
        }

        Item item = catalog[itemId];
        drawItemImage(canvas, index, itemId, x, y, width);
        if (slots[index][1] > 1) {
            rect(canvas, x + width - 34, y + 5, 28, 19, 6, 0xD9000000);
            txt(canvas, "×" + slots[index][1], x + width - 20, y + 19, 11, WHITE, bold, Paint.Align.CENTER);
        }
        String label = itemId == 8 ? "Скин " + itemSkin(index)
                : itemId == 9 ? "Акс. " + itemAccessory(index) : item.name;
        fitText(canvas, label, x + width / 2f, y + height - 9, 10, WHITE, bold, width - 12);
    }

    private void drawItemImage(Canvas canvas, int index, int itemId, float x, float y, float width) {
        if (itemId == 8 || itemId == 9) {
            int model = itemId == 9 ? itemAccessory(index) : itemSkin(index);
            Bitmap preview = ModelPreview.get(model, itemId == 9 ? 2 : 0, 35);
            if (preview != null) {
                paint.setColor(WHITE);
                canvas.drawBitmap(preview, null,
                        new RectF(x + width * .22f, y + 9, x + width * .78f, y + 79), paint);
            } else {
                drawImage(canvas, itemId == 9 && model == 18926
                        ? drawableId(catalog[itemId].icon) : 0, x + 20, y + 9, width - 40, 69);
                if (ModelPreview.request(model, itemId == 9 ? 2 : 0, 35)) postInvalidateDelayed(500);
            }
        } else {
            drawImage(canvas, drawableId(catalog[itemId].icon), x + 14, y + 9, width - 28, 69);
        }
    }

    private void drawDetails(Canvas canvas) {
        txt(canvas, "ПРЕДМЕТ", 980, 125, 17, TEXT, header, Paint.Align.LEFT);
        if (selected < 0 || slots[selected][0] == 0) {
            rect(canvas, 980, 151, 244, 214, 12, CELL_EMPTY);
            txt(canvas, "Выберите предмет", 1102, 254, 16, 0xFF89919E, body, Paint.Align.CENTER);
            txt(canvas, "для просмотра", 1102, 278, 16, 0xFF89919E, body, Paint.Align.CENTER);
            detailButton(canvas, "ИСПОЛЬЗОВАТЬ", -10, 980, 395, false);
            detailButton(canvas, "ИНФОРМАЦИЯ", -11, 980, 447, false);
            detailButton(canvas, "ПРОДАТЬ", -12, 980, 499, false);
            detailButton(canvas, "УДАЛИТЬ", -13, 980, 551, false);
            return;
        }

        int id = slots[selected][0];
        Item item = catalog[id];
        rect(canvas, 980, 151, 244, 192, 12, 0xFF181B21);
        drawItemImage(canvas, selected, id, 1002, 164, 200);
        fitText(canvas, item.name, 1102, 371, 18, WHITE, bold, 230);
        txt(canvas, "Количество: " + slots[selected][1], 982, 408, 13, TEXT, body, Paint.Align.LEFT);
        txt(canvas, "Вес: " + String.format(Locale.US, "%.2f кг", item.grams / 1000f),
                982, 432, 13, TEXT, body, Paint.Align.LEFT);
        if (item.price > 0) txt(canvas, "Цена продажи: " + item.price + " ₽", 982, 456, 13, TEXT, body, Paint.Align.LEFT);
        drawDescription(canvas, item.description, 982, 486, 235, 13, 3);
        boolean usable = selected < 24;
        boolean sellable = item.price > 0 && selected < 24;
        detailButton(canvas, "ИСПОЛЬЗОВАТЬ", -10, 980, 535, usable);
        detailButton(canvas, "ИНФОРМАЦИЯ", -11, 980, 583, true);
        detailButton(canvas, "ПРОДАТЬ", -12, 980, 631, sellable);
        detailButton(canvas, "УДАЛИТЬ", -13, 1107, 631, selected < 24);
    }

    private void drawDescription(Canvas canvas, String text, float x, float y, float maxWidth, float size, int maxLines) {
        if (text == null || text.isEmpty()) return;
        paint.setTypeface(body);
        paint.setTextSize(size);
        String[] words = text.split("\\s+");
        StringBuilder line = new StringBuilder();
        int row = 0;
        for (String word : words) {
            String candidate = line.length() == 0 ? word : line + " " + word;
            if (paint.measureText(candidate) > maxWidth && line.length() > 0) {
                txt(canvas, line.toString(), x, y + row * 17, size, TEXT, body, Paint.Align.LEFT);
                row++;
                line.setLength(0);
                if (row >= maxLines) return;
                line.append(word);
            } else {
                line.setLength(0);
                line.append(candidate);
            }
        }
        if (row < maxLines && line.length() > 0)
            txt(canvas, line.toString(), x, y + row * 17, size, TEXT, body, Paint.Align.LEFT);
    }

    private void detailButton(Canvas canvas, String title, int code, float x, float y, boolean enabled) {
        int color = !enabled ? 0xFF333943 : code == -10 ? 0xFFB32234 : 0xFF303640;
        float width = code == -12 || code == -13 ? 117 : 244;
        rect(canvas, x, y, width, 40, 8, color);
        if (enabled) border(canvas, x, y, width, 40, 8,
                code == -10 ? 0xFFEA5361 : 0xFF444B58, 1);
        fitText(canvas, title, x + width / 2f, y + 26, 12,
                enabled ? WHITE : 0xFF777F8B, bold, width - 12);
    }

    private void drawModal(Canvas canvas) {
        rect(canvas, 0, 0, DESIGN_W, DESIGN_H, 0, 0xA8000000);
        rect(canvas, 376, 194, 528, 332, 18, 0xFF222630);
        border(canvas, 376, 194, 528, 332, 18, 0xFF414854, 1);
        Item item = catalog[slots[selected][0]];
        String title = modal == 2 ? "Информация" : modal == 3 ? "Продать предмет"
                : modal == 4 ? "Удалить предмет" : item.name;
        txt(canvas, title, 410, 236, 21, WHITE, bold, Paint.Align.LEFT);
        drawDescription(canvas, modal == 2 ? item.description :
                "Количество: " + slots[selected][1] + "    Вес: " +
                        String.format(Locale.US, "%.2f кг", item.grams / 1000f),
                410, 274, 450, 15, 4);
        if (modal == 3 || modal == 4) {
            button(canvas, "−", 425, 384, 48, 40, 0xFF343A45);
            button(canvas, Integer.toString(amount), 485, 384, 82, 40, 0xFF181B21);
            button(canvas, "+", 579, 384, 48, 40, 0xFF343A45);
            if (modal == 3) txt(canvas, (amount * item.price) + " ₽", 850, 410, 16, 0xFF91DC91, bold, Paint.Align.RIGHT);
        }
        String action = modal == 1
                ? (slots[selected][0] == 1 ? (selected >= 24 ? "Извлечь" : "Вставить")
                : slots[selected][0] == 9 ? (selected >= 24 ? "Снять" : "Надеть") : "Использовать")
                : modal == 2 ? "Понятно" : modal == 3 ? "Продать" : "Удалить";
        button(canvas, action, 410, 458, 220, 48, modal == 4 ? 0xFFB34343 : 0xFFB32234);
        button(canvas, "Назад", 646, 458, 220, 48, 0xFF343A45);
    }

    private void button(Canvas canvas, String title, float x, float y, float width, float height, int color) {
        rect(canvas, x, y, width, height, 8, color);
        fitText(canvas, title, x + width / 2f, y + height / 2f + 5, 13, WHITE, bold, width - 12);
    }

    private void rect(Canvas canvas, float x, float y, float width, float height, float radius, int color) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color);
        paint.setShader(null);
        canvas.drawRoundRect(x, y, x + width, y + height, radius, radius, paint);
    }

    private void border(Canvas canvas, float x, float y, float width, float height, float radius, int color, float stroke) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(stroke);
        paint.setColor(color);
        paint.setShader(null);
        canvas.drawRoundRect(x, y, x + width, y + height, radius, radius, paint);
        paint.setStyle(Paint.Style.FILL);
    }

    private void txt(Canvas canvas, String value, float x, float y, float size, int color,
                     Typeface typeface, Paint.Align align) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color);
        paint.setTextSize(size);
        paint.setTypeface(typeface);
        paint.setTextAlign(align);
        paint.setShader(null);
        canvas.drawText(value, x, y, paint);
    }

    private void fitText(Canvas canvas, String value, float x, float y, float size, int color,
                         Typeface typeface, float maxWidth) {
        paint.setTypeface(typeface);
        paint.setTextSize(size);
        String shown = value == null ? "" : value;
        while (shown.length() > 1 && paint.measureText(shown) > maxWidth)
            shown = shown.substring(0, shown.length() - 1);
        if (!shown.equals(value) && shown.length() > 1) shown = shown.substring(0, shown.length() - 1) + "…";
        txt(canvas, shown, x, y, size, color, typeface, Paint.Align.CENTER);
    }

    private int drawableId(String name) {
        return getResources().getIdentifier(name, "drawable", getContext().getPackageName());
    }

    private void drawImage(Canvas canvas, int id, float x, float y, float width, float height) {
        if (id == 0) return;
        if (!images.containsKey(id)) images.put(id, BitmapFactory.decodeResource(getResources(), id));
        Bitmap bitmap = images.get(id);
        if (bitmap == null || bitmap.isRecycled()) return;
        float factor = Math.min(width / bitmap.getWidth(), height / bitmap.getHeight());
        float drawWidth = bitmap.getWidth() * factor;
        float drawHeight = bitmap.getHeight() * factor;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(WHITE);
        canvas.drawBitmap(bitmap, null, new RectF(x + (width - drawWidth) / 2,
                y + (height - drawHeight) / 2, x + (width + drawWidth) / 2,
                y + (height + drawHeight) / 2), paint);
    }

    private int itemAccessory(int slot) {
        int model = slots[slot][2];
        return model > 0 && model <= 20000 ? model : 18926;
    }

    private int itemSkin(int slot) {
        int model = slots[slot][2];
        return model < 1 || model > 20000 || model == 74 ? 23 : model;
    }

    private int hitSlot(float x, float y) {
        if (x >= 337 && x <= 337 + 6 * 98 && y >= 143 && y < 143 + 4 * 130) {
            int col = (int) ((x - 337) / 98);
            int row = (int) ((y - 143) / 130);
            float localX = (x - 337) % 98;
            float localY = (y - 143) % 130;
            if (col < 6 && row < 4 && localX <= 90 && localY <= 120) return row * 6 + col;
        }
        if (x >= 40 && x <= 40 + 2 * 128 && y >= 470 && y < 470 + 3 * 63) {
            int col = (int) ((x - 40) / 128);
            int row = (int) ((y - 470) / 63);
            float localX = (x - 40) % 128;
            float localY = (y - 470) % 63;
            if (col < 2 && row < 3 && localX <= 118 && localY <= 56) return 24 + row * 2 + col;
        }
        return -1;
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        if (scale <= 0f) return true;
        float x = (event.getX() - offsetX) / scale;
        float y = (event.getY() - offsetY) / scale;
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            downX = x;
            downY = y;
            downSlot = hitSlot(x, y);
            return true;
        }
        if (event.getActionMasked() != MotionEvent.ACTION_UP) return true;
        boolean dragged = Math.hypot(x - downX, y - downY) > 28;

        if (modal != 0) {
            handleModalTouch(x, y);
            invalidate();
            return true;
        }

        if (x >= 1184 && y <= 78) {
            if (listener != null) listener.closeRequested();
            return true;
        }

        int endSlot = hitSlot(x, y);
        if (dragged && downSlot >= 0 && downSlot < 24 && endSlot >= 0 && endSlot != downSlot) {
            selected = endSlot;
            if (listener != null) listener.action(4, downSlot, endSlot, 0);
        } else if (endSlot >= 0 && endSlot == downSlot) {
            selected = slots[endSlot][0] == 0 ? -1 : endSlot;
        } else if (selected >= 0 && slots[selected][0] != 0) {
            if (inside(x, y, 980, 535, 244, 40) && selected < 24) modal = 1;
            else if (inside(x, y, 980, 583, 244, 40)) modal = 2;
            else if (inside(x, y, 980, 631, 117, 40) && catalog[slots[selected][0]].price > 0 && selected < 24) modal = 3;
            else if (inside(x, y, 1107, 631, 117, 40) && selected < 24) modal = 4;
            amount = 1;
        }
        invalidate();
        performClick();
        return true;
    }

    private void handleModalTouch(float x, float y) {
        if ((modal == 3 || modal == 4) && inside(x, y, 425, 384, 48, 40)) {
            amount = Math.max(1, amount - 1);
        } else if ((modal == 3 || modal == 4) && inside(x, y, 579, 384, 48, 40)) {
            amount = Math.min(slots[selected][1], amount + 1);
        } else if (inside(x, y, 410, 458, 220, 48)) {
            int action = modal == 1 ? 1 : modal == 3 ? 2 : modal == 4 ? 3 : 0;
            int slot = selected;
            modal = 0;
            if (action != 0 && listener != null) listener.action(action, slot, -1, amount);
        } else if (inside(x, y, 646, 458, 220, 48) || !inside(x, y, 376, 194, 528, 332)) {
            modal = 0;
        }
    }

    private boolean inside(float x, float y, float left, float top, float width, float height) {
        return x >= left && x <= left + width && y >= top && y <= top + height;
    }

    public boolean dismissModal() {
        if (modal == 0) return false;
        modal = 0;
        invalidate();
        return true;
    }

    @Override public boolean performClick() {
        super.performClick();
        return true;
    }
}
