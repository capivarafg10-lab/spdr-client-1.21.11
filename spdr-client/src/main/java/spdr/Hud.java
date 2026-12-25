package spdr;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.*;
import org.lwjgl.glfw.GLFW;
import java.util.ArrayDeque;

public class Hud {
    static final int RED = 0xFFE0162B, BLUE = 0xFF1E5BFF, BLACK = 0xB0000000, WHITE = 0xFFFFFFFF;
    private static final ArrayDeque<Long> LEFT = new ArrayDeque<>(), RIGHT = new ArrayDeque<>();
    private static boolean wasL, wasR;

    static void box(DrawContext c, int x, int y, int w, int h, int accent) {
        c.fill(x, y, x + w, y + h, BLACK);
        c.fill(x, y, x + 2, y + h, accent);
    }

    private static int line(DrawContext c, String text, int y) {
        var font = MinecraftClient.getInstance().textRenderer;
        box(c, 4, y, font.getWidth(text) + 10, 13, RED);
        c.drawTextWithShadow(font, text, 10, y + 3, WHITE);
        return y + 15;
    }

    private static boolean click(MinecraftClient mc, int button, boolean was, ArrayDeque<Long> q) {
        boolean down = mc.currentScreen == null
                && GLFW.glfwGetMouseButton(mc.getWindow().getHandle(), button) == GLFW.GLFW_PRESS;
        long now = System.currentTimeMillis();
        if (down && !was) q.add(now);
        while (!q.isEmpty() && now - q.peek() > 1000) q.poll();
        return down;
    }

    private static void key(DrawContext c, String label, boolean down, int x, int y, int w) {
        c.fill(x, y, x + w, y + 18, down ? RED : BLACK);
        c.fill(x, y + 17, x + w, y + 18, BLUE);
        c.drawCenteredTextWithShadow(MinecraftClient.getInstance().textRenderer, label, x + w / 2, y + 5, WHITE);
    }

    public static void render(DrawContext c, RenderTickCounter tick) {
        var mc = MinecraftClient.getInstance();
        var p = mc.player;
        if (p == null || mc.options.hudHidden) return;
        wasL = click(mc, GLFW.GLFW_MOUSE_BUTTON_LEFT, wasL, LEFT);
        wasR = click(mc, GLFW.GLFW_MOUSE_BUTTON_RIGHT, wasR, RIGHT);

        int y = 4;
        if (Config.on("Logo SPDR")) y = line(c, "§c§lSPDR §9§lCLIENT §f❄", y);
        if (Config.on("FPS")) y = line(c, "FPS: " + mc.getCurrentFps(), y);
        if (Config.on("Ping") && mc.getNetworkHandler() != null) {
            var e = mc.getNetworkHandler().getPlayerListEntry(p.getUuid());
            if (e != null) y = line(c, "Ping: " + e.getLatency() + " ms", y);
        }
        if (Config.on("CPS")) y = line(c, "CPS: " + LEFT.size() + " | " + RIGHT.size(), y);
        if (Config.on("Coordenadas")) y = line(c, String.format("XYZ: %d %d %d (%s)",
                p.getBlockX(), p.getBlockY(), p.getBlockZ(), p.getHorizontalFacing().asString()), y);
        if (Config.on("Teclas")) {
            var o = mc.options;
            key(c, "W", o.forwardKey.isPressed(), 24, y + 2, 18);
            key(c, "A", o.leftKey.isPressed(), 4, y + 22, 18);
            key(c, "S", o.backKey.isPressed(), 24, y + 22, 18);
            key(c, "D", o.rightKey.isPressed(), 44, y + 22, 18);
            key(c, "LMB", wasL, 4, y + 42, 28);
            key(c, "RMB", wasR, 34, y + 42, 28);
            key(c, "ESPAÇO", o.jumpKey.isPressed(), 4, y + 62, 58);
            y += 84;
        }
        if (Config.on("Poções")) {
            for (var e : p.getStatusEffects()) {
                int s = e.getDuration() / 20;
                String time = e.isInfinite() ? "∞" : String.format("%d:%02d", s / 60, s % 60);
                y = line(c, e.getEffectType().value().getName().getString() + " "
                        + (e.getAmplifier() + 1) + "  " + time, y);
            }
        }

        int w = c.getScaledWindowWidth(), h = c.getScaledWindowHeight();
        if (Config.on("Itens PvP/CPvP")) {
            Item[] items = {Items.TOTEM_OF_UNDYING, Items.END_CRYSTAL, Items.OBSIDIAN, Items.RESPAWN_ANCHOR,
                    Items.GLOWSTONE, Items.GOLDEN_APPLE, Items.ENDER_PEARL, Items.EXPERIENCE_BOTTLE};
            int iy = 4;
            for (Item item : items) {
                int n = 0;
                var inv = p.getInventory();
                for (int i = 0; i < inv.size(); i++)
                    if (inv.getStack(i).isOf(item)) n += inv.getStack(i).getCount();
                if (n == 0) continue;
                box(c, w - 46, iy, 42, 18, BLUE);
                c.drawItem(new ItemStack(item), w - 43, iy + 1);
                c.drawTextWithShadow(mc.textRenderer, String.valueOf(n), w - 24, iy + 5, WHITE);
                iy += 20;
            }
        }
        if (Config.on("Armadura")) {
            int x = w / 2 + 98;
            for (var slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                    EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                ItemStack s = p.getEquippedStack(slot);
                if (s.isEmpty()) continue;
                box(c, x, h - 32, 24, 30, BLUE);
                c.drawItem(s, x + 5, h - 30);
                if (s.isDamageable()) {
                    int pct = 100 * (s.getMaxDamage() - s.getDamage()) / s.getMaxDamage();
                    c.drawCenteredTextWithShadow(mc.textRenderer, pct + "%", x + 13, h - 12,
                            pct < 25 ? RED : WHITE);
                }
                x += 26;
            }
        }
    }
}
