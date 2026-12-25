package spdr;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;

public class Binds {
    static final String[] IDS = {"sprint", "circulo", "potato", "limpo", "hud", "keys", "armor", "items", "free", "play", "next"};
    static final String[] NAMES = {"Sprint", "Círculo", "Potato", "Cristal limpo", "HUD todo",
            "Teclas", "Armadura", "Itens", "Free Look", "Play/Pausa", "Próxima"};
    private static final boolean[] was = new boolean[IDS.length];
    public static boolean freeLook;
    public static float yaw, pitch;
    private static Perspective before;

    static int code(String id) { return Config.num("tecla." + id, id.equals("free") ? 342 : -1); }

    static String keyName(String id) {
        return code(id) < 0 ? "nenhuma" : InputUtil.Type.KEYSYM.createFromCode(code(id)).getLocalizedText().getString();
    }

    static void tick(MinecraftClient mc) {
        Music.tick();
        boolean free = false;
        for (int i = 0; i < IDS.length; i++) {
            String id = IDS[i];
            boolean down = mc.player != null && mc.currentScreen == null && code(id) >= 0
                    && InputUtil.isKeyPressed(mc.getWindow(), code(id));
            if (id.equals("free")) free = down;
            else if (down && !was[i]) toggle(mc, id, NAMES[i]);
            was[i] = down;
        }
        if (free && !freeLook) {
            before = mc.options.getPerspective();
            yaw = mc.player.getYaw();
            pitch = mc.player.getPitch();
            mc.options.setPerspective(Perspective.THIRD_PERSON_BACK);
            freeLook = true;
        } else if (!free && freeLook) {
            freeLook = false;
            mc.options.setPerspective(before);
        }
    }

    private static void toggle(MinecraftClient mc, String id, String name) {
        if (id.equals("play") || id.equals("next")) {
            Music.send(id.equals("play") ? "toggle" : "next");
            return;
        }
        boolean on;
        if (id.equals("potato") || id.equals("limpo")) {
            on = !Visual.packOn(id);
            if (id.equals("potato")) Visual.potato(); else Visual.togglePack(id);
        } else {
            String key = id.equals("keys") || id.equals("armor") || id.equals("items") ? id + ".on" : id;
            on = !Config.flag(key, !id.equals("circulo"));
            Config.set(key, on);
            Config.save();
        }
        mc.player.sendMessage(Text.literal("SPDR: " + name + (on ? " §aligado" : " §cdesligado")), true);
    }
}
