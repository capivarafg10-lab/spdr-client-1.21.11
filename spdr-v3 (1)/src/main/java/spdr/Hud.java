package spdr;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.*;
import org.lwjgl.glfw.GLFW;
import java.time.LocalTime;
import java.util.*;

public class Hud {
    public static final int[] COLORS = {0xFFE0162B, 0xFF1E5BFF, 0xFFFFFFFF, 0xFF101018,
            0xFF22C55E, 0xFFFACC15, 0xFFA855F7, 0xFFEC4899, 0xFF22D3EE};
    public static final String[] COLOR_NAMES = {"Vermelho", "Azul", "Branco", "Preto",
            "Verde", "Amarelo", "Roxo", "Rosa", "Ciano"};

    public static class El {
        public final String id, name;
        private final int dx, dy;
        public int w, h;
        El(String id, String name, int dx, int dy) { this.id = id; this.name = name; this.dx = dx; this.dy = dy; }
        public boolean on() { return Config.flag(id + ".on", true); }
        public float scale() { return Config.num(id + ".s", 100) / 100f; }
        public int x(int sw) { return Math.max(0, Math.min(Config.num(id + ".x", dx), sw - (int) (w * scale()))); }
        public int y(int sh) { return Math.max(0, Math.min(Config.num(id + ".y", dy), sh - (int) (h * scale()))); }
        int color(String part, int def) { return COLORS[Math.floorMod(Config.num(id + "." + part, def), COLORS.length)]; }
    }

    public static final List<El> ELEMENTS = List.of(
            new El("logo", "Logo SPDR", 4, 4), new El("fps", "FPS", 4, 20), new El("ping", "Ping", 4, 36),
            new El("cps", "CPS", 4, 52), new El("xyz", "Coordenadas", 4, 68), new El("hora", "Relógio", 4, 84),
            new El("keys", "Teclas", 4, 102), new El("fx", "Poções", 4, 190),
            new El("alvo", "Vida do alvo", 9999, 120),
            new El("musica", "Música", 9999, 80),
            new El("items", "Itens PvP", 9999, 4), new El("armor", "Armadura", 9999, 9999));

    private static final ArrayDeque<Long> LEFT = new ArrayDeque<>(), RIGHT = new ArrayDeque<>();
    private static boolean wasL, wasR;

    private static boolean click(MinecraftClient mc, int button, boolean was, ArrayDeque<Long> q) {
        boolean down = mc.currentScreen == null
                && GLFW.glfwGetMouseButton(mc.getWindow().getHandle(), button) == GLFW.GLFW_PRESS;
        long now = System.currentTimeMillis();
        if (down && !was) q.add(now);
        while (!q.isEmpty() && now - q.peek() > 1000) q.poll();
        return down;
    }

    public static void render(DrawContext c, RenderTickCounter tick) {
        var mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden || mc.currentScreen instanceof Screens.Edit) return;
        wasL = click(mc, 0, wasL, LEFT);
        wasR = click(mc, 1, wasR, RIGHT);
        if (Config.flag("hud", true)) for (El e : ELEMENTS) if (e.on()) draw(c, e, false);
    }

    public static void draw(DrawContext c, El e, boolean preview) {
        var m = c.getMatrices();
        m.pushMatrix();
        m.translate((float) e.x(c.getScaledWindowWidth()), (float) e.y(c.getScaledWindowHeight()));
        m.scale(e.scale(), e.scale());
        content(c, e, preview);
        m.popMatrix();
    }

    private static void bg(DrawContext c, El e, int x, int y, int w, int h, int accent) {
        if (Config.flag(e.id + ".bg", true)) c.fill(x, y, x + w, y + h, 0xA0000000);
        c.fill(x, y, x + 2, y + h, accent);
    }

    private static void text(DrawContext c, El e, String s, int y) {
        var f = MinecraftClient.getInstance().textRenderer;
        int w = f.getWidth(s) + 10;
        bg(c, e, 0, y, w, 13, e.color("c", 0));
        c.drawTextWithShadow(f, s, 6, y + 3, e.color("t", 2));
        e.w = Math.max(e.w, w);
        e.h = y + 13;
    }

    private static void key(DrawContext c, El e, String label, boolean down, int x, int y, int w, int press) {
        if (down) c.fill(x, y, x + w, y + 18, press);
        else if (Config.flag(e.id + ".bg", true)) c.fill(x, y, x + w, y + 18, 0xA0000000);
        c.fill(x, y + 17, x + w, y + 18, press);
        c.drawCenteredTextWithShadow(MinecraftClient.getInstance().textRenderer, label, x + w / 2, y + 5, e.color("t", 2));
    }

    private static void content(DrawContext c, El e, boolean preview) {
        var mc = MinecraftClient.getInstance();
        var p = mc.player;
        e.w = 0;
        e.h = 0;
        switch (e.id) {
            case "logo" -> text(c, e, "SPDR CLIENT ❄", 0);
            case "fps" -> text(c, e, "FPS: " + mc.getCurrentFps(), 0);
            case "ping" -> {
                var entry = mc.getNetworkHandler().getPlayerListEntry(p.getUuid());
                text(c, e, "Ping: " + (entry == null ? 0 : entry.getLatency()) + " ms", 0);
            }
            case "cps" -> text(c, e, "CPS: " + LEFT.size() + " | " + RIGHT.size(), 0);
            case "xyz" -> text(c, e, "XYZ: " + p.getBlockX() + " " + p.getBlockY() + " " + p.getBlockZ()
                    + " (" + p.getHorizontalFacing().asString() + ")", 0);
            case "hora" -> {
                var t = LocalTime.now();
                text(c, e, String.format("%02d:%02d", t.getHour(), t.getMinute()), 0);
            }
            case "alvo" -> {
                var t = mc.targetedEntity instanceof net.minecraft.entity.LivingEntity l && !l.isInvisible() ? l : null;
                if (t == null && !preview) return;
                String name = t == null ? "Alvo" : t.getName().getString();
                float hp = t == null ? 14 : t.getHealth(), max = t == null ? 20 : t.getMaxHealth();
                int w = Math.max(90, mc.textRenderer.getWidth(name) + 12);
                bg(c, e, 0, 0, w, 30, e.color("c", 0));
                c.drawTextWithShadow(mc.textRenderer, name, 6, 3, e.color("t", 2));
                c.fill(6, 14, w - 4, 18, 0xFF333333);
                c.fill(6, 14, 6 + (int) ((w - 10) * Math.min(1, hp / max)), 18, e.color("c", 0));
                c.drawTextWithShadow(mc.textRenderer, String.format("%.1f ❤", hp), 6, 20, e.color("t", 2));
                e.w = w;
                e.h = 30;
            }
            case "musica" -> {
                if (Music.title.isEmpty() && !preview) return;
                String name = Music.title.isEmpty() ? "Nenhuma música" : mc.textRenderer.trimToWidth(Music.title, 140);
                bg(c, e, 0, 0, 152, 36, e.color("c", 0));
                c.drawTextWithShadow(mc.textRenderer, name, 6, 3, e.color("t", 2));
                c.drawTextWithShadow(mc.textRenderer, mc.textRenderer.trimToWidth(Music.artist, 140), 6, 14, 0xFFAAAAAA);
                c.fill(6, 28, 146, 31, 0xFF333333);
                if (Music.dur > 0) c.fill(6, 28, 6 + 140 * Music.pos / Music.dur, 31, e.color("c", 0));
                e.w = 152;
                e.h = 36;
            }
            case "keys" -> {
                var o = mc.options;
                int col = e.color("c", 0), space = e.color("c2", 1);
                key(c, e, "W", o.forwardKey.isPressed(), 20, 0, 18, col);
                key(c, e, "A", o.leftKey.isPressed(), 0, 20, 18, col);
                key(c, e, "S", o.backKey.isPressed(), 20, 20, 18, col);
                key(c, e, "D", o.rightKey.isPressed(), 40, 20, 18, col);
                key(c, e, "LMB", wasL, 0, 40, 28, col);
                key(c, e, "RMB", wasR, 30, 40, 28, col);
                key(c, e, "ESPAÇO", o.jumpKey.isPressed(), 0, 60, 58, space);
                e.w = 58;
                e.h = 78;
            }
            case "fx" -> {
                int y = 0;
                for (var s : p.getStatusEffects()) {
                    int sec = s.getDuration() / 20;
                    String time = s.isInfinite() ? "∞" : String.format("%d:%02d", sec / 60, sec % 60);
                    text(c, e, s.getEffectType().value().getName().getString() + " "
                            + (s.getAmplifier() + 1) + "  " + time, y);
                    y += 15;
                }
                if (y == 0 && preview) text(c, e, "Poções", 0);
            }
            case "items" -> {
                Item[] list = {Items.TOTEM_OF_UNDYING, Items.END_CRYSTAL, Items.OBSIDIAN, Items.RESPAWN_ANCHOR,
                        Items.GLOWSTONE, Items.GOLDEN_APPLE, Items.ENDER_PEARL, Items.EXPERIENCE_BOTTLE};
                var inv = p.getInventory();
                int y = 0;
                for (Item item : list) {
                    int n = 0;
                    for (int i = 0; i < inv.size(); i++)
                        if (inv.getStack(i).isOf(item)) n += inv.getStack(i).getCount();
                    if (n == 0 && !preview) continue;
                    bg(c, e, 0, y, 44, 18, e.color("c", 1));
                    c.drawItem(new ItemStack(item), 4, y + 1);
                    c.drawTextWithShadow(mc.textRenderer, "" + n, 23, y + 5, e.color("t", 2));
                    y += 20;
                }
                e.w = 44;
                e.h = y;
            }
            case "armor" -> {
                int x = 0;
                for (var slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                        EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                    ItemStack s = p.getEquippedStack(slot);
                    if (s.isEmpty() && !preview) continue;
                    bg(c, e, x, 0, 26, 30, e.color("c", 1));
                    c.drawItem(s, x + 6, 2);
                    if (s.isDamageable()) c.drawCenteredTextWithShadow(mc.textRenderer,
                            100 * (s.getMaxDamage() - s.getDamage()) / s.getMaxDamage() + "%", x + 14, 20, e.color("t", 2));
                    x += 28;
                }
                e.w = x;
                e.h = 30;
            }
        }
    }
}
