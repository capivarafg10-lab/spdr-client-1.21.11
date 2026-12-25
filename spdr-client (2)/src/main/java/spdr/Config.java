package spdr;

import net.fabricmc.loader.api.FabricLoader;
import java.io.*;
import java.nio.file.*;
import java.util.*;

public class Config {
    private static final Properties P = new Properties();

    private static Path file(String n) { return FabricLoader.getInstance().getConfigDir().resolve(n + ".properties"); }
    public static int num(String k, int def) {
        try { return Integer.parseInt(P.getProperty(k, "" + def)); } catch (NumberFormatException e) { return def; }
    }
    public static boolean flag(String k, boolean def) { return Boolean.parseBoolean(P.getProperty(k, "" + def)); }
    public static void set(String k, Object v) { P.setProperty(k, String.valueOf(v)); }
    public static void save() { write("spdr2"); }
    public static void load() { read("spdr2"); }
    public static void reset() { P.clear(); save(); }

    public static void write(String name) {
        try (Writer w = Files.newBufferedWriter(file(name))) { P.store(w, "SPDR"); }
        catch (IOException e) { e.printStackTrace(); }
    }

    public static boolean read(String name) {
        if (!Files.exists(file(name))) return false;
        try (Reader r = Files.newBufferedReader(file(name))) { P.clear(); P.load(r); return true; }
        catch (IOException e) { e.printStackTrace(); return false; }
    }
}
