package com.colegio.model;

import java.util.Arrays;
import java.util.List;

/** Roles del sistema (coinciden con el ENUM de la tabla usuarios). */
public final class Roles {

    public static final String SUPER_ADMIN = "SUPER_ADMIN";
    public static final String ADMIN = "ADMIN";
    public static final String SECRETARIA = "SECRETARIA";
    public static final String MAESTRO = "MAESTRO";
    public static final String BIBLIOTECARIO = "BIBLIOTECARIO";
    public static final String ESTUDIANTE = "ESTUDIANTE";
    public static final String PERSONAL = "PERSONAL";

    /** Roles que solo puede gestionar un Super Admin. */
    public static final List<String> ADMINISTRATIVOS = Arrays.asList(SUPER_ADMIN, ADMIN);

    /** Roles que puede gestionar un Admin (CU-05). */
    public static final List<String> OPERATIVOS =
            Arrays.asList(SECRETARIA, MAESTRO, ESTUDIANTE, BIBLIOTECARIO, PERSONAL);

    private Roles() {
    }

    public static boolean esValido(String rol) {
        return ADMINISTRATIVOS.contains(rol) || OPERATIVOS.contains(rol);
    }
}
