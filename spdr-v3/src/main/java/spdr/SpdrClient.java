package spdr;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class SpdrClient implements ClientModInitializer {
    private Integer oldFov;

    @Override
    public void onInitializeClient() {
        Config.load();
        Visual.init();
        var cat = KeyBinding.Category.create(Identifier.of("spdr", "main"));
        var menu = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.spdr.menu",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, cat));
        var zoom = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.spdr.zoom",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C, cat));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (menu.wasPressed()) mc.setScreen(new Screens.Menu());
            if (zoom.isPressed() && oldFov == null) {
                oldFov = mc.options.getFov().getValue();
                mc.options.getFov().setValue(30);
            } else if (!zoom.isPressed() && oldFov != null) {
                mc.options.getFov().setValue(oldFov);
                oldFov = null;
            }
            // igual a segurar a tecla de correr enquanto anda para frente
            if (mc.player != null && mc.currentScreen == null && Config.flag("sprint", true)
                    && mc.options.forwardKey.isPressed()) mc.options.sprintKey.setPressed(true);
        });

        ClientTickEvents.END_CLIENT_TICK.register(Visual::circles);

        ClientTickEvents.END_CLIENT_TICK.register(Binds::tick);

        HudElementRegistry.addLast(Identifier.of("spdr", "hud"), Hud::render);
        HudElementRegistry.replaceElement(VanillaHudElements.STATUS_EFFECTS,
                old -> (c, t) -> { if (!Config.flag("semIcones", false)) old.render(c, t); });
        HudElementRegistry.replaceElement(VanillaHudElements.SCOREBOARD,
                old -> (c, t) -> { if (!Config.flag("semPlacar", false)) old.render(c, t); });
    }
}
