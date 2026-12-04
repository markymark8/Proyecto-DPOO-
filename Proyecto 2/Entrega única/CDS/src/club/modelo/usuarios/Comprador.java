package club.modelo.usuarios;

public interface Comprador {

    String getNombre();

    int getPuntosFidelidad();

    void sumarPuntos(int puntos);

    void restarPuntos(int puntos);
}
