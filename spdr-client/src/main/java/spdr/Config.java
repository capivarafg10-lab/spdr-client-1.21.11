package spdr;

import net.fabricmc.loader.api.FabricLoader;
import java.io.*;
import java.nio.file.*;
import java.util.*;

public class Config {
    public static final String[] MODS = {"Logo SPDR", "FPS", "Ping", "CPS", "Coordenadas",
            "Teclas", "Armadura", "Itens PvP/CPvP", "Poções", "Sprint automático", "Neve no menu"};
    private static final Properties P = new Properties();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("spdr.properties");

    public static boolean on(String name) { return Boolean.parseBoolean(P.getProperty(name, "true")); }

    public static void toggle(String name) {
        P.setProperty(name, String.valueOf(!on(name)));
        try (Writer w = Files.newBufferedWriter(FILE)) { P.store(w, "SPDR"); }
        catch (IOException e) { e.printStackTrace(); }
    }

    public static void load() {
        if (!Files.exists(FILE)) return;
        try (Reader r = Files.newBufferedReader(FILE)) { P.load(r); }
        catch (IOException e) { e.printStackTrace(); }
    }
}
