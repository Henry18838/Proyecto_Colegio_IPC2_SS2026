package com.colegio.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/** Acceso a MySQL. Cada llamada abre una conexión; úsala siempre con try-with-resources. */
public final class Db {

    static {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private Db() {
    }

    public static Connection get() throws SQLException {
        return DriverManager.getConnection(
                Config.get("db.url"), Config.get("db.user"), Config.get("db.password"));
    }
}
