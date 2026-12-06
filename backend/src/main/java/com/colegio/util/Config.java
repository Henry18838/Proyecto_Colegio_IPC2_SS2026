package com.colegio.util;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Lee app.properties del classpath. Cada valor puede sobrescribirse con una variable de
 * entorno (db.url -> DB_URL) o con una propiedad de sistema (-Ddb.url=...).
 */
public final class Config {

    private static final Properties PROPS = new Properties();

    static {
        try (InputStream in = Config.class.getClassLoader().getResourceAsStream("app.properties")) {
            if (in != null) {
                PROPS.load(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
            }
        } catch (IOException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private Config() {
    }

    public static String get(String key) {
        String sys = System.getProperty(key);
        if (sys != null) {
            return sys;
        }
        String env = System.getenv(key.toUpperCase().replace('.', '_'));
        if (env != null) {
            return env;
        }
        String value = PROPS.getProperty(key);
        return value == null ? "" : value.trim();
    }

    public static String get(String key, String defaultValue) {
        String v = get(key);
        return v.isEmpty() ? defaultValue : v;
    }

    public static int getInt(String key, int defaultValue) {
        try {
            return Integer.parseInt(get(key));
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    public static boolean getBoolean(String key) {
        return Boolean.parseBoolean(get(key));
    }
}
