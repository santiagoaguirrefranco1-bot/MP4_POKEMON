package Vista;

import Modelo.Jugador;

import java.util.List;
import java.util.function.Consumer;

public interface VistaJuego {

    //acciones que el jugador puede pedir desde el tablero 
    enum Accion {
        ENERGIA("Adjuntar energia"),
        ENTRENADOR("Jugar entrenador"),
        BANCO("Colocar en banco"),
        RETIRAR("Retirar activo"),
        EVOLUCIONAR("Evolucionar"),
        ATACAR("Atacar"),
        PASAR("Pasar turno"),
        GUARDAR("Guardar partida");

        private final String texto;

        Accion(String texto) {
            this.texto = texto;
        }

        public String getTexto() {
            return texto;
        }
    }

    //eventos 
    void setOyenteIniciar(Runnable oyente);
    void setOyenteContinuar(Runnable oyente);
    void setOyenteAccion(Consumer<Accion> oyente);

    //datos del formulario de inicio
    String getNombre1();
    String getNombre2();
    int getMazo1();
    int getMazo2();

    //pantallas
    //abrir() en la GUI muestra la ventana y devuelve el control, en la consola ejecuta el ciclo 
    //de lectura y no devuelve hasta que termina el programa
    void abrir();
    void mostrarInicio();
    void mostrarTransicion(String nombreJugador);   // cada vista decide como mostrar "Turno de ..."
    void mostrarTablero();
    void cerrar();

    //mensajes
    void mostrarError(String mensaje);
    void mostrarInfo(String titulo, String mensaje);
    int pedirOpcion(String titulo, List<String> opciones, boolean permitirCancelar);
    void anunciarGanador(Jugador ganador, String motivo);
    boolean preguntarOtraPartida();                  // true = jugar otra partida, false = salir

    //registro de eventos
    void limpiarLog();
    void agregarLog(String mensaje);

    //entrada de texto para persistencia (rutas de archivo)
    String pedirTexto(String mensaje);

    //tablero
    void pintarTablero(Jugador actual, Jugador rival, int turno, int premiosParaGanar);
    void configurarAccion(Accion accion, boolean habilitada, String motivo);
    int getIndiceCartaSeleccionada();
}