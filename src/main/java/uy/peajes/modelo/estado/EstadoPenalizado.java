package uy.peajes.modelo.estado;

public class EstadoPenalizado extends EstadoPropietario {

    public EstadoPenalizado() {
        super("Penalizado", "Puede transitar, pero sin bonificaciones ni notificaciones.");
    }

    @Override
    public boolean aplicaBonificaciones() { return false; }

    @Override
    public boolean recibeNotificaciones() { return false; }
}
