package com.panda.autowarden;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import java.io.*;
import java.nio.file.Path;

public class Config {
    public boolean autoWarden = false;
    public boolean walkTrainer = false;
    public boolean autoReturnHome = true;
    public boolean autoEat = true;
    public boolean autoInvisibility = true;
    public boolean autoDump = true;
    public String tpCommand = "clan home";
    public String tpName = "warden";
    public String homeCommand = "home";
    public String homeName = "home";
    public int chestsBeforeReturn = 5;
    public int eatThreshold = 18;
    public int scanRadius = 64;
    public int stuckTicks = 20;
    public String lang = "RU";

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("autowarden.json");
    private static Config instance;

    public static Config get() {
        if (instance == null) instance = load();
        return instance;
    }

    public static Config load() {
        try {
            if (PATH.toFile().exists()) {
                try (Reader r = new FileReader(PATH.toFile())) {
                    return GSON.fromJson(r, Config.class);
                }
            }
        } catch (Exception ignored) {}
        Config c = new Config();
        c.save();
        return c;
    }

    public void save() {
        try {
            PATH.getParent().toFile().mkdirs();
            try (Writer w = new FileWriter(PATH.toFile())) {
                GSON.toJson(this, w);
            }
        } catch (Exception ignored) {}
    }

    public boolean isRu() { return "RU".equalsIgnoreCase(lang); }
    public void toggleLang() { lang = isRu() ? "EN" : "RU"; }
}
