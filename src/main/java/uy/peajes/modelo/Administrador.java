package uy.peajes.modelo;

public class Administrador implements Usuario {

    private final String cedula;
    private final String hashPassword;
    private final String nombre;

    public Administrador(String cedula, String hashPassword, String nombre) {
        this.cedula = cedula;
        this.hashPassword = hashPassword;
        this.nombre = nombre;
    }

    @Override public String getCedula() { return cedula; }
    @Override public String getNombre() { return nombre; }
    @Override public String getHashPassword() { return hashPassword; }
}
