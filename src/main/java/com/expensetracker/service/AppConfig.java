package com.expensetracker.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

/**
 * Loads configuration from app.properties and initializes java.util.logging.
 */
public final class AppConfig {
    private static final Properties PROPERTIES = new Properties();
    private static boolean loggingConfigured = false;

    static {
        try (InputStream in = AppConfig.class.getResourceAsStream("/app.properties")) {
            if (in != null) {
                PROPERTIES.load(in);
            }
        } catch (IOException e) {
            System.err.println("Failed to load app.properties: " + e.getMessage());
        }
    }

    private AppConfig() {}

    public static String get(String key, String defaultValue) {
        return PROPERTIES.getProperty(key, defaultValue);
    }

    public static synchronized void initLogging() {
        if (loggingConfigured) {
            return;
        }
        try {
            Path logPath = Paths.get(get("log.file", "data/app.log"));
            if (logPath.getParent() != null) {
                Files.createDirectories(logPath.getParent());
            }
            Logger rootLogger = Logger.getLogger("com.expensetracker");
            rootLogger.setLevel(Level.INFO);
            FileHandler fileHandler = new FileHandler(logPath.toString(), true);
            fileHandler.setFormatter(new SimpleFormatter());
            rootLogger.addHandler(fileHandler);
            loggingConfigured = true;
        } catch (IOException e) {
            System.err.println("Could not initialize file logging: " + e.getMessage());
        }
    }
}
