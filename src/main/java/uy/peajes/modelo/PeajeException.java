package uy.peajes.modelo;

/** Regla de negocio que no se cumple. El mensaje se muestra tal cual al usuario. */
public class PeajeException extends Exception {

    public enum Tipo { DATOS_INVALIDOS, NO_AUTENTICADO, NO_PERMITIDO, NO_ENCONTRADO, REGLA_DE_NEGOCIO }

    private final Tipo tipo;

    public PeajeException(String mensaje) {
        this(Tipo.REGLA_DE_NEGOCIO, mensaje);
    }

    public PeajeException(Tipo tipo, String mensaje) {
        super(mensaje);
        this.tipo = tipo;
    }

    public Tipo getTipo() { return tipo; }
}
