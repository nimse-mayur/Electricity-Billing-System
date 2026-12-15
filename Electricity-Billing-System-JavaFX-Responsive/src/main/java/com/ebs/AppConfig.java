package com.ebs;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

final class AppConfig {
    private static final Properties LOCAL_PROPERTIES = loadLocalProperties();

    private AppConfig() {
    }

    static String get(String key, String defaultValue) {
        String environmentValue = System.getenv(key);
        if (environmentValue != null) {
            return environmentValue;
        }
        return LOCAL_PROPERTIES.getProperty(key, defaultValue);
    }

    private static Properties loadLocalProperties() {
        Properties properties = new Properties();
        Path configPath = Path.of("private.properties");
        if (!Files.exists(configPath)) {
            return properties;
        }
        try (InputStream input = Files.newInputStream(configPath)) {
            properties.load(input);
            return properties;
        } catch (IOException ex) {
            throw new IllegalStateException("Could not read " + configPath, ex);
        }
    }
}
