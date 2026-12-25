package spdr;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class MenuScreen extends Screen {
    private static final int W = 300, H = 210;

    public MenuScreen() { super(Text.literal("SPDR Client")); }

    @Override public boolean shouldPause() { return false; }

    @Override
    public void renderBackground(DrawContext c, int mx, int my, float delta) {
        c.fill(0, 0, width, height, 0xA0050814);
    }

    private static void thread(DrawContext c, double x1, double y1, double x2, double y2) {
        int steps = (int) Math.max(Math.abs(x2 - x1), Math.abs(y2 - y1));
        for (int i = 0; i <= steps; i++) {
            int x = (int) (x1 + (x2 - x1) * i / steps), y = (int) (y1 + (y2 - y1) * i / steps);
            c.fill(x, y, x + 1, y + 1, 0x70FFFFFF);
        }
    }

    // teia de canto, desenho próprio
    private static void web(DrawContext c, int x, int y, int dir) {
        double[] a = {0, Math.PI / 8, Math.PI / 4, 3 * Math.PI / 8, Math.PI / 2};
        for (int i = 0; i < a.length; i++) {
            thread(c, x, y, x + dir * 90 * Math.cos(a[i]), y + 90 * Math.sin(a[i]));
            for (int r = 25; i > 0 && r <= 75; r += 25)
                thread(c, x + dir * r * Math.cos(a[i - 1]), y + r * Math.sin(a[i - 1]),
                        x + dir * r * Math.cos(a[i]), y + r * Math.sin(a[i]));
        }
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        web(c, 0, 0, 1);
        web(c, width - 1, 0, -1);
        int x = (width - W) / 2, y = (height - H) / 2;
        c.fill(x - 2, y - 2, x + W + 2, y + H + 2, Hud.BLUE);
        c.fill(x, y, x + W, y + H, 0xF00A0A12);
        c.fill(x, y, x + W, y + 30, Hud.RED);
        c.drawCenteredTextWithShadow(textRenderer, "§lSPDR CLIENT", width / 2, y + 7, Hud.WHITE);
        c.drawCenteredTextWithShadow(textRenderer, "❄ Feliz Natal! ❄", width / 2, y + 18, Hud.WHITE);
        // pisca-pisca
        long t = System.currentTimeMillis() / 500;
        int[] colors = {Hud.RED, Hud.BLUE, Hud.WHITE};
        for (int i = 0; i < W; i += 15) {
            int col = colors[(int) ((i / 15 + t) % 3)];
            c.fill(x + i + 5, y + 32, x + i + 9, y + 37, col);
        }
        for (int i = 0; i < Config.MODS.length; i++) {
            int bx = x + 8 + (i % 2) * 146, by = y + 44 + (i / 2) * 27;
            boolean on = Config.on(Config.MODS[i]);
            boolean hover = mx >= bx && mx < bx + 138 && my >= by && my < by + 22;
            c.fill(bx, by, bx + 138, by + 22, hover ? 0xFF2A2A40 : 0xFF151522);
            c.fill(bx, by, bx + 4, by + 22, on ? Hud.RED : 0xFF555555);
            c.drawTextWithShadow(textRenderer, Config.MODS[i], bx + 9, by + 7, on ? Hud.WHITE : 0xFF888888);
        }
        if (Config.on("Neve no menu")) {
            long ms = System.currentTimeMillis();
            for (int i = 0; i < 80; i++) {
                int sx = (int) ((i * 97L + ms / 90) % Math.max(width, 1));
                int sy = (int) ((i * 53L + ms / (25 + i % 4 * 8)) % Math.max(height, 1));
                c.fill(sx, sy, sx + 2, sy + 2, 0xCCFFFFFF);
            }
        }
        super.render(c, mx, my, delta);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        int x = (width - W) / 2, y = (height - H) / 2;
        for (int i = 0; click.button() == 0 && i < Config.MODS.length; i++) {
            int bx = x + 8 + (i % 2) * 146, by = y + 44 + (i / 2) * 27;
            if (click.x() >= bx && click.x() < bx + 138 && click.y() >= by && click.y() < by + 22) {
                Config.toggle(Config.MODS[i]);
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (input.key() == GLFW.GLFW_KEY_RIGHT_SHIFT) { close(); return true; }
        return super.keyPressed(input);
    }
}
