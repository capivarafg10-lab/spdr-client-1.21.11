package spdr;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ConfirmLinkScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.option.SimpleOption;
import net.minecraft.text.Text;

public class Screens {
    static abstract class Base extends Screen {
        Base(String title) { super(Text.literal(title)); }
        @Override public boolean shouldPause() { return false; }

        void button(String label, int x, int y, int w, Runnable action) {
            addDrawableChild(ButtonWidget.builder(Text.literal(label), b -> action.run()).dimensions(x, y, w, 20).build());
        }

        @Override
        public void renderBackground(DrawContext c, int mx, int my, float delta) {
            c.fill(0, 0, width, height, 0xB0050814);
            c.fill(0, 0, width, 3, Hud.COLORS[0]);
            c.fill(0, height - 3, width, height, Hud.COLORS[1]);
            Visual.background(c, width, height);
            long ms = System.currentTimeMillis();
            Visual.christmas(c, width, height, ms);
            for (int i = 0; i < 70 && Config.flag("neve", true); i++) {
                int x = (int) ((i * 97L + ms / 90) % Math.max(width, 1));
                int y = (int) ((i * 53L + ms / (25 + i % 4 * 8)) % Math.max(height, 1));
                c.fill(x, y, x + 2, y + 2, 0xCCFFFFFF);
            }
        }

        int titleX() { return width / 2; }

        @Override
        public void render(DrawContext c, int mx, int my, float delta) {
            super.render(c, mx, my, delta);
            c.drawCenteredTextWithShadow(textRenderer, title, titleX(), 8, 0xFFFFFFFF);
        }

        @Override
        public boolean keyPressed(KeyInput input) {
            if (input.key() == 344) { client.setScreen(null); return true; } // Shift direito
            return super.keyPressed(input);
        }
    }

    public static class Menu extends Base {
        public Menu() { super("§c§lSPDR §9§lCLIENT §f❄ Feliz Natal"); }

        private final long opened = System.currentTimeMillis();

        @Override int titleX() { return 164; }

        @Override
        public void render(DrawContext c, int mx, int my, float delta) {
            float left = 1 - Math.min(1f, (System.currentTimeMillis() - opened) / 350f);
            var m = c.getMatrices();
            m.pushMatrix();
            m.translate(-330 * left * left * left, 0f);
            c.fill(0, 0, 328, height, 0xD00A0A14);
            c.fill(328, 0, 330, height, Hud.COLORS[0]);
            super.render(c, mx, my, delta);
            m.popMatrix();
        }

        @Override
        protected void init() {
            for (int i = 0; i < Hud.ELEMENTS.size(); i++) {
                Hud.El e = Hud.ELEMENTS.get(i);
                int x = 10 + (i % 2) * 156, y = 26 + (i / 2) * 23;
                button((e.on() ? "§a● " : "§7○ ") + e.name, x, y, 128, () -> {
                    Config.set(e.id + ".on", !e.on());
                    Config.save();
                    clearAndInit();
                });
                button("⚙", x + 130, y, 22, () -> client.setScreen(new Settings(e)));
            }
            button("§cMover HUD", 10, 170, 152, () -> client.setScreen(new Edit()));
            button("§9Extras e Perfis", 166, 170, 152, () -> client.setScreen(new Extras()));
            button("§aPvP e Visual", 10, 193, 152, () -> client.setScreen(new Pvp()));
            button("§2♫ Spotify", 10, 216, 308, () -> client.setScreen(new Player()));
            button("§eTeclas e Free Look", 166, 193, 152, () -> client.setScreen(new Keys()));
        }
    }

    static class Player extends Base {
        Player() { super("Spotify"); }

        @Override
        protected void init() {
            int x = width / 2 - 100;
            button("⏮", x, 100, 64, () -> Music.send("prev"));
            button("⏯", x + 68, 100, 64, () -> Music.send("toggle"));
            button("⏭", x + 136, 100, 64, () -> Music.send("next"));
            button("-10s", x, 123, 98, () -> Music.send("seek " + Math.max(0, Music.pos - 10)));
            button("+10s", x + 102, 123, 98, () -> Music.send("seek " + (Music.pos + 10)));
            button("Player: " + (Config.flag("spotify", false) ? "§aligado" : "§7desligado"), x, 150, 200, () -> {
                Config.set("spotify", !Config.flag("spotify", false));
                Config.save();
                clearAndInit();
            });
            button("Voltar", x, 175, 200, this::close);
        }

        @Override
        public void render(DrawContext c, int mx, int my, float delta) {
            super.render(c, mx, my, delta);
            int x = width / 2 - 100;
            String name = Music.title.isEmpty() ? "Ligue o player e toque algo no app do Spotify" : Music.title;
            c.drawCenteredTextWithShadow(textRenderer, name, width / 2, 40, 0xFFFFFFFF);
            c.drawCenteredTextWithShadow(textRenderer, Music.artist, width / 2, 54, 0xFFAAAAAA);
            c.fill(x, 74, x + 200, 80, 0xFF333333);
            if (Music.dur > 0) c.fill(x, 74, x + 200 * Music.pos / Music.dur, 80, 0xFF1DB954);
            c.drawTextWithShadow(textRenderer, Music.time(Music.pos), x, 85, 0xFFFFFFFF);
            c.drawTextWithShadow(textRenderer, Music.time(Music.dur), x + 172, 85, 0xFFFFFFFF);
        }

        @Override
        public boolean mouseClicked(Click click, boolean doubled) {
            double x = click.x() - (width / 2 - 100), y = click.y();
            if (x >= 0 && x <= 200 && y >= 70 && y <= 84 && Music.dur > 0) {
                Music.send("seek " + (int) (x / 200 * Music.dur));
                return true;
            }
            return super.mouseClicked(click, doubled);
        }

        @Override public void close() { client.setScreen(new Menu()); }
    }

    static class Keys extends Base {
        private String waiting;
        Keys() { super("Clique e aperte a tecla (Esc limpa)"); }

        @Override
        protected void init() {
            for (int i = 0; i < Binds.IDS.length; i++) {
                String id = Binds.IDS[i];
                String key = id.equals(waiting) ? "§e..." : Binds.keyName(id);
                button(Binds.NAMES[i] + ": " + key, width / 2 - 154 + (i % 2) * 156, 30 + (i / 2) * 23, 152,
                        () -> { waiting = id; clearAndInit(); });
            }
            button("Voltar", width / 2 - 100, 170, 200, this::close);
        }

        @Override
        public boolean keyPressed(KeyInput input) {
            if (waiting == null) return super.keyPressed(input);
            Config.set("tecla." + waiting, input.key() == 256 ? -1 : input.key());
            Config.save();
            waiting = null;
            clearAndInit();
            return true;
        }

        @Override public void close() { client.setScreen(new Menu()); }
    }

    static class Pvp extends Base {
        Pvp() { super("PvP e Visual"); }

        private void option(String label, boolean on, int y, Runnable action) {
            button(label + (on ? ": §aSim" : ": §7Não"), width / 2 - 100, y, 200, () -> { action.run(); clearAndInit(); });
        }

        private void flip(String key, boolean def) { Config.set(key, !Config.flag(key, def)); Config.save(); }

        @Override
        protected void init() {
            option("Modo Potato", Visual.packOn("potato"), 30, Visual::potato);
            option("Obsidiana e cristal limpos", Visual.packOn("limpo"), 53, () -> Visual.togglePack("limpo"));
            option("Círculo nos pés", Config.flag("circulo", false), 76, () -> flip("circulo", false));
            option("Imagem de fundo", Config.flag("fundo", true), 99, () -> flip("fundo", true));
            button("Trocar skin (site oficial)", width / 2 - 100, 122, 200, () -> ConfirmLinkScreen.open(this,
                    "https://www.minecraft.net/msaprofile/mygames/editskin"));
            button("Voltar", width / 2 - 100, 155, 200, this::close);
        }

        @Override public void close() { client.setScreen(new Menu()); }
    }

    static class Settings extends Base {
        private final Hud.El e;
        Settings(Hud.El e) { super("Ajustes: " + e.name); this.e = e; }

        private void change(String k, Object v) { Config.set(e.id + "." + k, v); Config.save(); clearAndInit(); }

        private void color(String label, String part, int def, int y) {
            int n = Math.floorMod(Config.num(e.id + "." + part, def), Hud.COLORS.length);
            button(label + ": " + Hud.COLOR_NAMES[n], width / 2 - 100, y, 200,
                    () -> change(part, (n + 1) % Hud.COLORS.length));
        }

        @Override
        protected void init() {
            int x = width / 2 - 100, size = Config.num(e.id + ".s", 100);
            color(e.id.equals("keys") ? "Cor das teclas" : "Cor de destaque", "c",
                    e.id.equals("items") || e.id.equals("armor") ? 1 : 0, 30);
            color("Cor do texto", "t", 2, 53);
            if (e.id.equals("keys")) color("Cor do ESPAÇO", "c2", 1, 76);
            button("Tamanho -", x, 99, 60, () -> change("s", Math.max(50, size - 10)));
            button(size + "%", x + 62, 99, 76, () -> change("s", 100));
            button("Tamanho +", x + 140, 99, 60, () -> change("s", Math.min(250, size + 10)));
            button("Fundo: " + (Config.flag(e.id + ".bg", true) ? "ligado" : "desligado"), x, 122, 200,
                    () -> change("bg", !Config.flag(e.id + ".bg", true)));
            button("Voltar", x, 150, 200, this::close);
        }

        @Override public void close() { client.setScreen(new Menu()); }
    }

    static class Extras extends Base {
        Extras() { super("Extras, efeitos e perfis"); }

        private void flag(String label, String key, boolean def, int x, int y) {
            button(label + (Config.flag(key, def) ? ": §aSim" : ": §7Não"), x, y, 152, () -> {
                Config.set(key, !Config.flag(key, def));
                Config.save();
                clearAndInit();
            });
        }

        private void effect(String label, SimpleOption<Double> o, int x, int y) {
            button(label + (o.getValue() > 0 ? ": §aLigado" : ": §7Desligado"), x, y, 152, () -> {
                o.setValue(o.getValue() > 0 ? 0.0 : 1.0);
                client.options.write();
                clearAndInit();
            });
        }

        @Override
        protected void init() {
            int a = width / 2 - 154, b = width / 2 + 2;
            var o = client.options;
            flag("Sprint automático", "sprint", true, a, 26);
            flag("Neve no menu", "neve", true, b, 26);
            flag("Esconder ícones poção", "semIcones", false, a, 49);
            flag("Esconder placar", "semPlacar", false, b, 49);
            button("Balanço da câmera" + (o.getBobView().getValue() ? ": §aSim" : ": §7Não"), a, 72, 152, () -> {
                o.getBobView().setValue(!o.getBobView().getValue());
                o.write();
                clearAndInit();
            });
            effect("Tremor de dano", o.getDamageTiltStrength(), b, 72);
            effect("Náusea", o.getDistortionEffectScale(), a, 95);
            effect("Escuridão", o.getDarknessEffectScale(), b, 95);
            for (int i = 1; i <= 3; i++) {
                String name = "spdr-perfil" + i;
                int x = a + (i - 1) * 104;
                button("Salvar perfil " + i, x, 122, 100, () -> Config.write(name));
                button("Usar perfil " + i, x, 145, 100, () -> {
                    if (Config.read(name)) Config.save();
                    clearAndInit();
                });
            }
            button("§cResetar tudo", a, 172, 152, () -> { Config.reset(); clearAndInit(); });
            button("Voltar", b, 172, 152, this::close);
        }

        @Override public void close() { client.setScreen(new Menu()); }
    }

    public static class Edit extends Base {
        private Hud.El drag;
        private double offX, offY;
        Edit() { super("Arraste | Botão direito: ajustes | Rodinha: tamanho"); }

        private Hud.El at(double mx, double my) {
            for (int i = Hud.ELEMENTS.size() - 1; i >= 0; i--) {
                Hud.El e = Hud.ELEMENTS.get(i);
                int x = e.x(width), y = e.y(height);
                if (e.on() && mx >= x && my >= y && mx < x + e.w * e.scale() && my < y + e.h * e.scale()) return e;
            }
            return null;
        }

        @Override
        public void renderBackground(DrawContext c, int mx, int my, float delta) {
            c.fill(0, 0, width, height, 0x50000000);
        }

        @Override
        public void render(DrawContext c, int mx, int my, float delta) {
            for (Hud.El e : Hud.ELEMENTS) if (e.on()) Hud.draw(c, e, true);
            super.render(c, mx, my, delta);
        }

        @Override
        public boolean mouseClicked(Click click, boolean doubled) {
            Hud.El e = at(click.x(), click.y());
            if (e == null) return super.mouseClicked(click, doubled);
            if (click.button() == 1) client.setScreen(new Settings(e));
            else {
                drag = e;
                offX = click.x() - e.x(width);
                offY = click.y() - e.y(height);
            }
            return true;
        }

        @Override
        public boolean mouseDragged(Click click, double dx, double dy) {
            if (drag == null) return false;
            Config.set(drag.id + ".x", (int) (click.x() - offX));
            Config.set(drag.id + ".y", (int) (click.y() - offY));
            return true;
        }

        @Override
        public boolean mouseReleased(Click click) {
            drag = null;
            Config.save();
            return true;
        }

        @Override
        public boolean mouseScrolled(double mx, double my, double h, double v) {
            Hud.El e = at(mx, my);
            if (e == null || v == 0) return false;
            int s = Config.num(e.id + ".s", 100) + (v > 0 ? 10 : -10);
            Config.set(e.id + ".s", Math.max(50, Math.min(250, s)));
            Config.save();
            return true;
        }

        @Override public void close() { Config.save(); client.setScreen(new Menu()); }
    }
}
