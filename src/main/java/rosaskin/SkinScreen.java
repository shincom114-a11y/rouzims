package rosaskin;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.function.IntUnaryOperator;

public class SkinScreen extends Screen {
    private static final int W = 310, H = 220, CELL = 9;
    private static final int[] PALETTE = {
            0xFF000000, 0xFF2B2B2B, 0xFF6E6E6E, 0xFFFFFFFF,
            0xFF4A0010, 0xFF9B0020, 0xFFE0143C, 0xFFFF6B8B,
            0xFFFFC1CC, 0xFF1F5C2E, 0xFF3FA34D, 0xFFD4AF37,
            0xFF5B2A86, 0xFF2456C8, 0xFF35C9D6, 0xFF6B4226};
    private static final String[] ROSE = {
            "...ddd.....",
            "..drrrd....",
            ".drpprrd...",
            ".drpddrd...",
            ".drrrprd...",
            "..ddrrd....",
            "....g......",
            ".ll.g......",
            "..llg.ll...",
            "....gll....",
            "....g......"};
    private static final String[] BUTTONS = {
            "Алая роза", "Чёрная роза", "Белая роза", "Очистить",
            "Копировать код", "Вставить код", "Сбросить", "ПРИМЕНИТЬ"};

    private final Identifier item;
    private int[] px;
    private int color = 0xFFE0143C;
    private int left, top;
    private String status = "ЛКМ рисует, ПКМ стирает";

    public SkinScreen(Identifier item) {
        super(Text.literal("RosaSkin"));
        this.item = item;
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        if (px == null) px = Skins.current(client, item);
    }

    @Override
    public void render(DrawContext g, int mx, int my, float delta) {
        g.fill(0, 0, width, height, 0xF0000000);
        for (int x = 4; x < width; x += 46) {
            rose(g, x, 2, 1);
            rose(g, x, height - 13, 1);
        }
        g.fill(left - 1, top - 1, left + W + 1, top + H + 1, 0xFF9B0020);
        g.fill(left, top, left + W, top + H, 0xFF000000);
        rose(g, left + W - 36, top + 4, 3);
        g.drawTextWithShadow(textRenderer, "RosaSkin: " + item.getPath(), left + 10, top + 10, 0xFFFF6B8B);

        for (int i = 0; i < 256; i++) {
            int x = left + 10 + i % 16 * CELL, y = top + 30 + i / 16 * CELL;
            g.fill(x, y, x + CELL, y + CELL, (i % 16 + i / 16) % 2 == 0 ? 0xFF141414 : 0xFF0A0A0A);
            if ((px[i] >>> 24) > 0) g.fill(x, y, x + CELL, y + CELL, px[i]);
        }
        for (int i = 0; i < 16; i++) {
            int x = left + 10 + i % 8 * 18, y = top + 179 + i / 8 * 14;
            g.fill(x, y, x + 16, y + 12, PALETTE[i] == color ? 0xFFFFFFFF : 0xFF4A0010);
            g.fill(x + 1, y + 1, x + 15, y + 11, PALETTE[i]);
        }
        for (int i = 0; i < BUTTONS.length; i++) {
            int x = left + 170, y = top + 40 + i * 18;
            boolean hover = inside(mx, my, x, y, 130, 15);
            g.fill(x, y, x + 130, y + 15, hover ? 0xFFE0143C : 0xFF4A0010);
            g.fill(x + 1, y + 1, x + 129, y + 14, 0xFF000000);
            g.drawCenteredTextWithShadow(textRenderer, BUTTONS[i], x + 65, y + 4, hover ? 0xFFFFFFFF : 0xFFFFC1CC);
        }
        g.drawTextWithShadow(textRenderer, status, left + 10, top + 209, 0xFF9E9E9E);
    }

    private void rose(DrawContext g, int x, int y, int s) {
        for (int r = 0; r < ROSE.length; r++)
            for (int c = 0; c < ROSE[r].length(); c++) {
                int col = switch (ROSE[r].charAt(c)) {
                    case 'd' -> 0xFF6A0016;
                    case 'r' -> 0xFFC4102F;
                    case 'p' -> 0xFFFF4D6D;
                    case 'g' -> 0xFF1F5C2E;
                    case 'l' -> 0xFF2F7D3E;
                    default -> 0;
                };
                if (col != 0) g.fill(x + c * s, y + r * s, x + (c + 1) * s, y + (r + 1) * s, col);
            }
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private boolean paint(double mx, double my, int button) {
        if (!inside(mx, my, left + 10, top + 30, 16 * CELL, 16 * CELL)) return false;
        int x = (int) (mx - left - 10) / CELL, y = (int) (my - top - 30) / CELL;
        px[y * 16 + x] = button == 1 ? 0 : color;
        return true;
    }

    /** Перекрашивает оригинал предмета, сохраняя тени. */
    private void tint(IntUnaryOperator shade) {
        int[] src = Skins.original(client, item);
        for (int i = 0; i < 256; i++) {
            int p = src[i];
            int light = (((p >> 16) & 255) * 30 + ((p >> 8) & 255) * 59 + (p & 255) * 11) / 100;
            px[i] = (p >>> 24) == 0 ? 0 : (p & 0xFF000000) | shade.applyAsInt(light);
        }
        status = "Нажми ПРИМЕНИТЬ";
    }

    private static int rgb(int r, int g, int b) {
        return (Math.min(r, 255) << 16) | (Math.min(g, 255) << 8) | Math.min(b, 255);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (paint(mx, my, button)) return true;
        for (int i = 0; i < 16; i++)
            if (inside(mx, my, left + 10 + i % 8 * 18, top + 179 + i / 8 * 14, 16, 12)) {
                color = PALETTE[i];
                return true;
            }
        for (int i = 0; i < BUTTONS.length; i++)
            if (inside(mx, my, left + 170, top + 40 + i * 18, 130, 15)) {
                press(i);
                return true;
            }
        return false;
    }

    private void press(int i) {
        switch (i) {
            case 0 -> tint(l -> rgb(l + 40, l / 6, l / 4));
            case 1 -> tint(l -> l > 150 ? rgb(l, l / 8, l / 5) : rgb(l / 4, l / 5, l / 4));
            case 2 -> tint(l -> rgb(l + 90, l + 70, l + 75));
            case 3 -> px = new int[256];
            case 4 -> {
                client.keyboard.setClipboard(Skins.encode(px));
                status = "Код скопирован, отправь другу";
            }
            case 5 -> {
                int[] pasted = Skins.decode(client.keyboard.getClipboard());
                if (pasted != null) px = pasted;
                status = pasted != null ? "Нажми ПРИМЕНИТЬ" : "В буфере нет кода скина";
            }
            case 6 -> {
                Skins.reset(client, item);
                px = Skins.original(client, item);
                status = "Вернул обычную текстуру";
            }
            case 7 -> {
                Skins.apply(client, item, px);
                status = "Готово! Скин уже в руке";
            }
            default -> { }
        }
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        return paint(mx, my, button);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
