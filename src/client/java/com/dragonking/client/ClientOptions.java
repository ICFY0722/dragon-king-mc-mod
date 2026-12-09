package com.dragonking.client;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class ClientOptions {
    public static boolean highVfx = true;
    public static boolean screenShakeEnabled = true;

    public static void load() {
        Path path = optionsPath();
        if (!Files.isRegularFile(path)) return;
        try (var input = Files.newInputStream(path)) {
            Properties options = new Properties();
            options.load(input);
            highVfx = Boolean.parseBoolean(options.getProperty("highVfx", "true"));
            screenShakeEnabled = Boolean.parseBoolean(options.getProperty("screenShake", "true"));
        } catch (IOException | IllegalArgumentException error) {
            org.slf4j.LoggerFactory.getLogger("dragonking").warn("Could not read client options", error);
        }
    }

    public static void toggleVfx() {
        highVfx = !highVfx;
        save();
    }

    public static void toggleShake() {
        screenShakeEnabled = !screenShakeEnabled;
        save();
    }

    private static Path optionsPath() {
        return FabricLoader.getInstance().getConfigDir().resolve("dragonking-client.properties");
    }

    private static void save() {
        Path path = optionsPath();
        Properties options = new Properties();
        options.setProperty("highVfx", Boolean.toString(highVfx));
        options.setProperty("screenShake", Boolean.toString(screenShakeEnabled));
        try {
            Files.createDirectories(path.getParent());
            try (var output = Files.newOutputStream(path)) {
                options.store(output, "Dragon King client options");
            }
        } catch (IOException error) {
            org.slf4j.LoggerFactory.getLogger("dragonking").warn("Could not save client options", error);
        }
    }
}
