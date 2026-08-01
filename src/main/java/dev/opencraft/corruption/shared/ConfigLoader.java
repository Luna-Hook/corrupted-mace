package dev.opencraft.corruption.shared;

import org.bukkit.configuration.file.YamlConfiguration;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class ConfigLoader {

    private ConfigLoader() {}

    public static YamlConfiguration loadOrCreate(File file, InputStream defaultStream, Logger logger) {
        if (!file.exists()) {
            try {
                file.getParentFile().mkdirs();
                if (defaultStream != null) {
                    Files.copy(defaultStream, file.toPath());
                } else {
                    file.createNewFile();
                }
            } catch (IOException e) {
                logger.log(Level.SEVERE, "Could not create config file: " + file, e);
            }
        }
        return YamlConfiguration.loadConfiguration(file);
    }

    public static void saveDefaultResource(File target, InputStream source, Logger logger) {
        if (!target.exists()) {
            try {
                target.getParentFile().mkdirs();
                Files.copy(source, target.toPath());
            } catch (IOException e) {
                logger.log(Level.SEVERE, "Could not save resource: " + target, e);
            }
        }
    }

    public static void copyResource(File target, InputStream source, Logger logger) {
        try {
            target.getParentFile().mkdirs();
            Files.copy(source, target.toPath());
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Could not copy resource: " + target, e);
        }
    }
}
