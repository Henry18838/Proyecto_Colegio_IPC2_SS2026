package com.colegio.crud;

/**
 * Describe una columna de una tabla: su tipo y sus reglas de validación.
 * Se usa para construir el SQL y validar los datos sin repetir código en cada módulo.
 */
public class Col {

    public enum Tipo { STRING, INT, LONG, DECIMAL, DATE, ENUM, BOOL }

    /** Nombre de la columna en MySQL (snake_case). */
    public final String columna;
    /** Clave que viaja en el JSON (camelCase). */
    public final String json;
    public final Tipo tipo;
    /** Nombre legible para los mensajes de error. */
    public final String etiqueta;

    public boolean requerido;
    public boolean soloLectura;
    public boolean buscable;
    public boolean unico;
    public boolean correo;
    public int max;
    public Double min;
    public boolean minExclusivo;
    public String[] valores = new String[0];

    private Col(String columna, String etiqueta, Tipo tipo) {
        this.columna = columna;
        this.json = aCamel(columna);
        this.etiqueta = etiqueta;
        this.tipo = tipo;
    }

    public static Col texto(String columna, String etiqueta, int max) {
        Col c = new Col(columna, etiqueta, Tipo.STRING);
        c.max = max;
        return c;
    }

    public static Col entero(String columna, String etiqueta) {
        return new Col(columna, etiqueta, Tipo.INT);
    }

    public static Col largo(String columna, String etiqueta) {
        return new Col(columna, etiqueta, Tipo.LONG);
    }

    public static Col decimal(String columna, String etiqueta) {
        return new Col(columna, etiqueta, Tipo.DECIMAL);
    }

    public static Col fecha(String columna, String etiqueta) {
        return new Col(columna, etiqueta, Tipo.DATE);
    }

    public static Col opcion(String columna, String etiqueta, String... valores) {
        Col c = new Col(columna, etiqueta, Tipo.ENUM);
        c.valores = valores;
        return c;
    }

    public static Col booleano(String columna, String etiqueta) {
        return new Col(columna, etiqueta, Tipo.BOOL);
    }

    public Col req() {
        this.requerido = true;
        return this;
    }

    public Col buscar() {
        this.buscable = true;
        return this;
    }

    public Col unico() {
        this.unico = true;
        return this;
    }

    public Col correo() {
        this.correo = true;
        return this;
    }

    public Col min(double valor) {
        this.min = valor;
        this.minExclusivo = false;
        return this;
    }

    public Col mayorQue(double valor) {
        this.min = valor;
        this.minExclusivo = true;
        return this;
    }

    /** La columna se muestra pero no se modifica desde el CRUD genérico. */
    public Col soloLectura() {
        this.soloLectura = true;
        return this;
    }

    /** fecha_contratacion -> fechaContratacion */
    static String aCamel(String s) {
        StringBuilder sb = new StringBuilder();
        boolean mayuscula = false;
        for (char ch : s.toCharArray()) {
            if (ch == '_') {
                mayuscula = true;
            } else {
                sb.append(mayuscula ? Character.toUpperCase(ch) : ch);
                mayuscula = false;
            }
        }
        return sb.toString();
    }
}
