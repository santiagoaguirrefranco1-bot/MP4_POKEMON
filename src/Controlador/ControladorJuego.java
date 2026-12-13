package Controlador;

import Modelo.CartaEntrenador;
import Modelo.ClaseAtaque;
import Modelo.ClaseCarta;
import Modelo.ClaseEvolucion;
import Modelo.ClasePokemon;
import Modelo.FabricaCartas;
import Modelo.Jugador;
import Modelo.Mazo;
import Modelo.OyentePartida;
import Modelo.Partida;
import Vista.VistaJuego;
import Vista.VistaJuego.Accion;

import java.util.ArrayList;
import java.util.List;
import Modelo.Excepciones.AccionNoPermitidaException;
import Modelo.Excepciones.CartaDesconocidaException;
import Modelo.Excepciones.MazoInvalidoException;

// CONTROLADOR del MVC.
// Es el intermediario entre la Vista y el Modelo.
// La vista avisa lo que hizo el usuario y este controlador decide que pedirle al modelo.
public class ControladorJuego implements OyentePartida {
    @FunctionalInterface
    private interface AccionModelo {
        void ejecutar() throws AccionNoPermitidaException;
    }
    private final VistaJuego vista;
    private Partida partida;

    public ControladorJuego(VistaJuego vista) {
        this.vista = vista;
        // La vista avisa por estos oyentes; el controlador decide que hacer.
        vista.setOyenteIniciar(this::alIniciar);
        vista.setOyenteContinuar(this::alContinuar);
        vista.setOyenteAccion(this::alAccion);
    }

    public void iniciar() {
        vista.mostrarInicio();
        vista.abrir();
    }

    // Observer: el modelo avisa y el controlador lo manda al registro de la vista.
    @Override
    public void alOcurrirEvento(String mensaje) {
        vista.agregarLog(mensaje);
    }

    // Inicio de la partida

    private void alIniciar() {
        String nombre1 = vista.getNombre1();
        String nombre2 = vista.getNombre2();

        if (nombre1.isEmpty() || nombre2.isEmpty()) {
            vista.mostrarError("Los dos entrenadores deben tener nombre");
            return;
        }

        // El combo de la vista empieza en 0 y crearMazo empieza en 1.
        try {
            Mazo mazo1 = FabricaCartas.crearMazo(vista.getMazo1() + 1);
            Mazo mazo2 = FabricaCartas.crearMazo(vista.getMazo2() + 1);
            mazo1.validar();
            mazo2.validar();
            iniciarPartida(new Jugador(nombre1, mazo1), new Jugador(nombre2, mazo2));
        } catch (MazoInvalidoException e) {
            vista.mostrarError("Mazo invalido: " + e.getMessage());
        } catch (CartaDesconocidaException e) {
            vista.mostrarError("El mazo tiene una carta desconocida: " + e.getMessage());
        } catch (AccionNoPermitidaException e) {
            vista.mostrarError("No se pudo preparar la partida: " + e.getMessage());
        }
    }

    private void iniciarPartida(Jugador j1, Jugador j2) throws AccionNoPermitidaException {
        partida = new Partida(j1, j2);
        partida.agregarOyente(this);
        vista.limpiarLog();
        vista.agregarLog("Comienza el duelo: " + j1.getNombre() + " vs " + j2.getNombre());

        prepararJugador(j1, j2);
        prepararJugador(j2, j1);

        siguienteTurno();
    }

    // Cada jugador prepara su campo por separado para no ver la mano del otro.
    private void prepararJugador(Jugador j, Jugador rival) throws AccionNoPermitidaException {
        vista.mostrarInfo("Preparacion", j.getNombre() + ", prepara tu campo. Que "
                + rival.getNombre() + " no mire la pantalla");
        partida.repartirManoInicial(j);

        List<ClasePokemon> basicos = partida.getBasicosEnMano(j);
        if (basicos.isEmpty()) {
            throw new AccionNoPermitidaException(j.getNombre() + " no tiene Pokemon basicos en la mano.");}
        int i = vista.pedirOpcion(j.getNombre() + ": elige tu Pokemon activo", nombres(basicos), false);
         if (i < 0) {
            throw new AccionNoPermitidaException("Debes elegir un Pokemon activo.");
        }
        partida.colocarActivoInicial(j, basicos.get(i));

        while (partida.puedeColocarMasEnBancoInicial(j)) {
            basicos = partida.getBasicosEnMano(j);
            i = vista.pedirOpcion(j.getNombre() + ": colocas un Pokemon en el banco?", nombres(basicos), true);
            if (i < 0) break;
            partida.colocarEnBancoInicial(j, basicos.get(i));
        }
    }

    // Transicion entre turnos

    private void siguienteTurno() {
        vista.mostrarTransicion(partida.getJugadorActual().getNombre());
    }

    private void alContinuar() {
        partida.comenzarTurno();
        if (partida.hayGanador()) {
            anunciarFin();
            return;
        }
        refrescar();
        vista.mostrarTablero();
    }

    private void anunciarFin() {
        vista.anunciarGanador(partida.getGanador(), partida.getMotivo());
        if (vista.preguntarOtraPartida()) {
            vista.mostrarInicio();
        } else {
            vista.cerrar();
        }
    }

    // Acciones del tablero: la vista solo avisa cual se pidio.

    private void alAccion(Accion accion) {
        if (partida == null) {
            vista.mostrarError("No hay una partida en curso.");
            return;
        }
        switch (accion) {
            case ENERGIA -> alAdjuntarEnergia();
            case ENTRENADOR -> alJugarEntrenador();
            case BANCO -> alColocarEnBanco();
            case RETIRAR -> alRetirar();
            case EVOLUCIONAR -> alEvolucionar();
            case ATACAR -> alAtacar();
            case PASAR -> ejecutar(partida::pasarTurno);
        }
    }

    private void alAdjuntarEnergia() {
        List<ClasePokemon> enJuego = partida.getJugadorActual().getPokemonEnJuego();
        if (enJuego.isEmpty()) {
            vista.mostrarError("No tienes Pokemon en juego.");
            return;
        }
        int i = vista.pedirOpcion("A que Pokemon adjuntas la energia?", etiquetas(enJuego), true);
        if (i < 0) return;
        ClasePokemon destino = enJuego.get(i);
        ejecutar(() -> partida.adjuntarEnergia(destino));
    }

    private void alJugarEntrenador() {
        ClaseCarta carta = cartaSeleccionada();
        if (carta == null) {
            vista.mostrarError("Selecciona primero una carta de tu mano");
            return;
        }
        if (!(carta instanceof CartaEntrenador entrenador)) {
            vista.mostrarError(carta.getNombre() + " no es una carta de entrenador");
            return;
        }
        Partida.Resultado puede = partida.validarJugarEntrenador(entrenador);
        if (!puede.exito()) {
            vista.mostrarError(puede.mensaje());
            return;
        }
        // Algunas cartas (Misty) necesitan que el jugador elija un Pokemon.
        ClasePokemon objetivo = null;
        if (entrenador.requiereObjetivo()) {
            List<ClasePokemon> objetivos = entrenador.getObjetivos(partida.getJugadorActual());
            int i = vista.pedirOpcion("Sobre cual Pokemon usas " + entrenador.getNombre() + "?",
                    etiquetas(objetivos), true);
            if (i < 0) return;
            objetivo = objetivos.get(i);
        }
        ClasePokemon objetivoFinal = objetivo;
        ejecutar(() -> partida.jugarEntrenador(entrenador, objetivoFinal));
    }

    private void alColocarEnBanco() {
        ClaseCarta carta = cartaSeleccionada();
        if (carta == null) {
            vista.mostrarError("Selecciona primero un Pokemon de tu mano");
            return;
        }
        if (!(carta instanceof ClasePokemon pokemon)) {
            vista.mostrarError(carta.getNombre() + " no es un Pokemon");
            return;
        }
        ejecutar(() -> partida.colocarEnBanco(pokemon));
    }

    private void alEvolucionar() {
        ClaseCarta carta = cartaSeleccionada();
        if (carta == null) {
            vista.mostrarError("Selecciona primero una carta de evolucion de tu mano");
            return;
        }
        if (!(carta instanceof ClaseEvolucion evolucion)) {
            vista.mostrarError(carta.getNombre() + " no es una carta de evolucion");
            return;
        }
        List<ClasePokemon> objetivos = partida.getObjetivosEvolucion(evolucion);
        if (objetivos.isEmpty()) {
            vista.mostrarError(evolucion.getNombre() + " necesita a " + evolucion.getEvolucionaDe()
                    + " en juego, que no haya entrado este turno ni haya evolucionado ya.");
            return;
        }
        ClasePokemon objetivo = objetivos.get(0);
        if (objetivos.size() > 1) { // si hay mas de uno posible, el jugador elige
            int i = vista.pedirOpcion("Cual Pokemon evolucionas?", etiquetas(objetivos), true);
            if (i < 0) return;
            objetivo = objetivos.get(i);
        }
        ClasePokemon objetivoFinal = objetivo;
        ejecutar(() -> partida.evolucionar(evolucion, objetivoFinal));
    }

    private void alRetirar() {
        Partida.Resultado puede = partida.validarRetirar();
        if (!puede.exito()) {
            vista.mostrarError(puede.mensaje());
            return;
        }
        List<ClasePokemon> banco = partida.getJugadorActual().getBanco();
        int i = vista.pedirOpcion("Que Pokemon pasa a activo?", etiquetas(banco), true);
        if (i < 0) return;
        ejecutar(() -> partida.retirar(i));
    }

    private void alAtacar() {
        Partida.Resultado puede = partida.validarAtacar();
        if (!puede.exito()) {
            vista.mostrarError(puede.mensaje());
            return;
        }
        ClasePokemon atacante = partida.getJugadorActual().getActivo();
        List<String> opciones = new ArrayList<>();
        for (int k = 0; k < atacante.getAtaques().size(); k++) {
            ClaseAtaque ataque = atacante.getAtaques().get(k);
            // Se avisa en la lista cuales ataques todavia no se pueden usar.
            opciones.add(ataque + (partida.validarAtaque(k).exito() ? "" : "  [sin energia]"));
        }
        int i = vista.pedirOpcion("Elige un ataque", opciones, true);
        if (i < 0) return;
        ejecutar(() -> partida.atacar(i));
    }

    // Muestra el error si fallo. Si no, decide que pantalla toca despues de la accion.
    private void ejecutar(AccionModelo accion) {
        try {
            accion.ejecutar();
            despuesDeAccion();
        } catch (AccionNoPermitidaException e) {
            vista.mostrarError(e.getMessage());
        }
    }
    private void despuesDeAccion() {
        resolverNuevoActivoPendiente();
        if (partida.hayGanador()) {
            refrescar();                 // el tablero queda detras del mensaje final
            anunciarFin();
        } else if (!partida.isTurnoEnCurso()) { // atacar y pasar terminan el turno
            siguienteTurno();            // no se repinta: la mano del otro jugador no debe aparecer aun
        } else {
            refrescar();                 // el turno sigue: se actualiza el tablero
        }
    }

    // Si un Pokemon activo fue derrotado, el modelo espera a que su dueno elija el reemplazo.
    private void resolverNuevoActivoPendiente() {
        Jugador pendiente = partida.getJugadorPendienteActivo();
        if (pendiente == null) return;
        int i = vista.pedirOpcion(pendiente.getNombre() + ": elige tu nuevo Pokemon activo",
                etiquetas(pendiente.getBanco()), false);
        try {
            partida.elegirNuevoActivo(i);
        } catch (AccionNoPermitidaException e) {
            vista.mostrarError(e.getMessage());
        }
    }

    // Actualizar la vista con el estado del modelo

    private void refrescar() {
        vista.pintarTablero(partida.getJugadorActual(), partida.getRival(),
                partida.getTurno(), partida.getPremiosParaGanar());
        actualizarBotones();
    }

    // Habilita cada boton segun lo que diga Partida; si no se puede, el motivo sale como tooltip.
    private void actualizarBotones() {
        configurar(Accion.ENERGIA, partida.validarAdjuntarEnergia());
        configurar(Accion.BANCO, partida.validarColocarEnBanco());
        configurar(Accion.RETIRAR, partida.validarRetirar());
        configurar(Accion.EVOLUCIONAR, partida.validarEvolucionar());
        configurar(Accion.ATACAR, partida.validarAtacar());
        vista.configurarAccion(Accion.ENTRENADOR, true, null);
        vista.configurarAccion(Accion.PASAR, true, null);
    }

    private void configurar(Accion accion, Partida.Resultado resultado) {
        vista.configurarAccion(accion, resultado.exito(), resultado.mensaje());
    }

    // Utilidades

    // La carta de la mano que esta seleccionada, o null si no hay ninguna.
    // La vista dice la posicion y el controlador la traduce a la carta del modelo.
    private ClaseCarta cartaSeleccionada() {
        int i = vista.getIndiceCartaSeleccionada();
        List<ClaseCarta> mano = partida.getJugadorActual().getMano();
        if (i < 0 || i >= mano.size()) return null;
        return mano.get(i);
    }

    private List<String> nombres(List<? extends ClaseCarta> cartas) {
        List<String> nombres = new ArrayList<>();
        for (ClaseCarta c : cartas) nombres.add(c.getNombre());
        return nombres;
    }

    // Nombre y PS de cada Pokemon.
    private List<String> etiquetas(List<ClasePokemon> pokemones) {
        List<String> etiquetas = new ArrayList<>();
        for (ClasePokemon p : pokemones) {
            etiquetas.add(p.getNombre() + " (" + p.getPsActual() + "/" + p.getPsMax() + " PS)");
        }
        return etiquetas;
    }
}
