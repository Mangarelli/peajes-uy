package uy.peajes.modelo;

public class Vehiculo {

    private final String matricula;
    private final String modelo;
    private final String color;
    private final Categoria categoria;
    private final Propietario propietario;

    public Vehiculo(String matricula, String modelo, String color, Categoria categoria, Propietario propietario) {
        this.matricula = matricula;
        this.modelo = modelo;
        this.color = color;
        this.categoria = categoria;
        this.propietario = propietario;
    }

    public String getMatricula() { return matricula; }
    public String getModelo() { return modelo; }
    public String getColor() { return color; }
    public Categoria getCategoria() { return categoria; }
    public Propietario getPropietario() { return propietario; }
}
