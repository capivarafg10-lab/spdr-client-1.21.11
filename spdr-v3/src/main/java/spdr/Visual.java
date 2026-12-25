package spdr;

import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourcePackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import javax.imageio.ImageIO;
import java.io.*;
import java.nio.file.*;

public class Visual {
    private static final Identifier BG = Identifier.of("spdr", "fundo");
    private static boolean loaded, hasImage;
    private static int ticks;

    static void init() {
        var mod = FabricLoader.getInstance().getModContainer("spdr").orElseThrow();
        for (String n : new String[]{"potato", "limpo"})
            ResourceManagerHelper.registerBuiltinResourcePack(Identifier.of("spdr", n), mod,
                    Text.literal("SPDR " + n), ResourcePackActivationType.NORMAL);
        try { Files.createDirectories(FabricLoader.getInstance().getConfigDir().resolve("spdr")); }
        catch (IOException e) { e.printStackTrace(); }
    }

    private static String packId(String name) {
        for (String id : MinecraftClient.getInstance().getResourcePackManager().getIds())
            if (id.startsWith("spdr") && id.endsWith(name)) return id;
        return null;
    }

    static boolean packOn(String name) {
        String id = packId(name);
        return id != null && MinecraftClient.getInstance().getResourcePackManager().getEnabledIds().contains(id);
    }

    static void togglePack(String name) {
        var mc = MinecraftClient.getInstance();
        String id = packId(name);
        if (id == null) return;
        if (packOn(name)) mc.getResourcePackManager().disable(id);
        else mc.getResourcePackManager().enable(id);
        mc.options.refreshResourcePacks(mc.getResourcePackManager());
    }

    static void potato() {
        var o = MinecraftClient.getInstance().options;
        boolean turnOn = !packOn("potato");
        if (turnOn) Config.set("distancia", o.getViewDistance().getValue());
        o.getViewDistance().setValue(turnOn ? 6 : Config.num("distancia", 12));
        o.getEntityShadows().setValue(!turnOn);
        Config.save();
        togglePack("potato");
        o.write();
    }

    static void circles(MinecraftClient mc) {
        if (mc.world == null || mc.player == null || !Config.flag("circulo", false) || ++ticks % 3 != 0) return;
        var dust = new DustParticleEffect(0xE0162B, 0.5f);
        for (var p : mc.world.getPlayers()) {
            // só quem está visível: nada de ver através de parede
            if (p == mc.player || p.isInvisible() || mc.player.distanceTo(p) > 16 || !mc.player.canSee(p)) continue;
            for (int i = 0; i < 16; i++) {
                double a = Math.PI * i / 8, r = p.getWidth() * 0.75;
                mc.world.addParticleClient(dust, p.getX() + Math.cos(a) * r, p.getY() + 0.05,
                        p.getZ() + Math.sin(a) * r, 0, 0, 0);
            }
        }
    }

    // carrega config/spdr/fundo.png (ou .jpg) do próprio computador
    private static void load() {
        loaded = true;
        for (String n : new String[]{"fundo.png", "fundo.jpg", "fundo.jpeg"}) {
            var file = FabricLoader.getInstance().getConfigDir().resolve("spdr").resolve(n);
            if (!Files.exists(file)) continue;
            try {
                var out = new ByteArrayOutputStream();
                ImageIO.write(ImageIO.read(file.toFile()), "png", out);
                var img = NativeImage.read(new ByteArrayInputStream(out.toByteArray()));
                MinecraftClient.getInstance().getTextureManager()
                        .registerTexture(BG, new NativeImageBackedTexture(() -> "spdr_fundo", img));
                hasImage = true;
                return;
            } catch (Exception e) { e.printStackTrace(); }
        }
    }

    static void background(DrawContext c, int w, int h) {
        if (!Config.flag("fundo", true)) return;
        if (!loaded) load();
        if (hasImage) c.drawTexture(RenderPipelines.GUI_TEXTURED, BG, 0, 0, 0f, 0f, w, h, w, h);
    }

    static void christmas(DrawContext c, int w, int h, long ms) {
        for (int i = 0; i < w; i += 16) {
            int col = Hud.COLORS[(int) ((i / 16 + ms / 400) % 3)];
            int y = 3 + (i / 16 % 2) * 2;
            c.fill(i + 6, y, i + 10, y + 6, col);
        }
        int x = w - 30;
        for (int i = 0; i < 24; i++) c.fill(x - i / 2, h - 36 + i, x + i / 2 + 1, h - 35 + i, 0xFF15803D);
        c.fill(x - 2, h - 12, x + 3, h - 6, 0xFF7C4A21);
        c.fill(x - 2, h - 40, x + 3, h - 35, ms / 500 % 2 == 0 ? 0xFFFACC15 : 0xFFFFFFFF);
    }
}
