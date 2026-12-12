package com.maison.util;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Fournit les connexions JDBC à la base maison_connectee.
 * Les paramètres sont lus dans db.properties (classpath).
 */
public final class DatabaseConnection {

    private static final Properties PROPS = new Properties();

    static {
        try (InputStream in = DatabaseConnection.class.getResourceAsStream("/db.properties")) {
            if (in == null) {
                throw new IllegalStateException("Fichier db.properties introuvable dans le classpath");
            }
            PROPS.load(in);
        } catch (IOException e) {
            throw new IllegalStateException("Lecture de db.properties impossible", e);
        }
    }

    private DatabaseConnection() {
        // classe utilitaire
    }

    /** Ouvre une nouvelle connexion. L'appelant doit la fermer (try-with-resources). */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(
                PROPS.getProperty("db.url"),
                PROPS.getProperty("db.user"),
                PROPS.getProperty("db.password"));
    }
}