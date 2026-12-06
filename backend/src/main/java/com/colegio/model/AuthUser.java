package com.colegio.model;

/** Usuario autenticado de la petición actual (sale del token JWT y se revalida en BD). */
public class AuthUser {

    private final long id;
    private final String username;
    private final String rol;

    public AuthUser(long id, String username, String rol) {
        this.id = id;
        this.username = username;
        this.rol = rol;
    }

    public long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getRol() {
        return rol;
    }
}
