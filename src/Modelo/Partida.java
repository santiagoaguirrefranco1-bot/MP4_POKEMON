package Modelo;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import Modelo.Excepciones.AccionNoPermitidaException;

public class Partida {
    private static final int PREMIOS_PARA_GANAR = 3;
    private static final int MAX_BANCO = 2;

    //El resultado de intentar una accion, si tuvo exito o el motivo por el que no se pudo
    public record Resultado(boolean exito, String mensaje) { }

    private final Jugador[] jugadores;
    private final List<OyentePartida> oyentes = new ArrayList<>();
    //La cola de turnos el jugador actual esta al frente y rota al final
    private final Deque<Jugador> ordenTurnos = new ArrayDeque<>();
    //Los turnos propios de cada jugador
    private final Map<Jugador, Integer> turnosJugados = new HashMap<>();
    private int turno = 0;                          // turno global (1, 2, 3...)
    private boolean turnoEnCurso = false;
    private Jugador ganador;
    private String motivo;
    private Jugador pendienteActivo;                // jugador que debe elegir nuevo activo tras un KO

    public Partida(Jugador j1, Jugador j2) {
        this.jugadores = new Jugador[] { j1, j2 };
        turnosJugados.put(j1, 0);
        turnosJugados.put(j2, 0);

        //Se elige al azar quien empieza pero la cola conserva el orden
        ordenTurnos.add(j1);
        ordenTurnos.add(j2);
        if (new Random().nextBoolean()) {
            ordenTurnos.addLast(ordenTurnos.removeFirst());
        }
    }

    //Reconstruccion para carga de partida, No sortea turno ni inicia acciones
    public static Partida restaurar(Jugador j1, Jugador j2, int turno, int[] turnosJugados,
        int indiceActual, boolean turnoEnCurso, int indiceGanador, String motivo, int indicePendienteActivo) {
        Partida p = new Partida(j1, j2, indiceActual);
        p.turno = Math.max(0, turno);
        if (turnosJugados != null && turnosJugados.length == 2) {
            p.turnosJugados.put(j1, Math.max(0, turnosJugados[0]));
            p.turnosJugados.put(j2, Math.max(0, turnosJugados[1]));
        }
        p.turnoEnCurso = turnoEnCurso;
        if (indiceGanador == 0 || indiceGanador == 1) {
            p.ganador = p.jugadores[indiceGanador];
            p.motivo = motivo;
        }
        if (indicePendienteActivo == 0 || indicePendienteActivo == 1) {
            p.pendienteActivo = p.jugadores[indicePendienteActivo];
        }
        return p;
    }

    private Partida(Jugador j1, Jugador j2, int indiceActual) {
        this.jugadores = new Jugador[] { j1, j2 };
        turnosJugados.put(j1, 0);
        turnosJugados.put(j2, 0);
        ordenTurnos.add(j1);
        ordenTurnos.add(j2);
        if (indiceActual == 1) {
            ordenTurnos.addLast(ordenTurnos.removeFirst());
        }
    }

    // Observer: quien quiera enterarse de lo que pasa se registra aqui.
    public void agregarOyente(OyentePartida oyente) {
        oyentes.add(oyente);
    }

    // Avisa a todos los oyentes (tambien lo usan las cartas).
    public void anunciar(String mensaje) {
        for (OyentePartida o : oyentes) {
            o.alOcurrirEvento(mensaje);
        }
    }

    public Jugador getJugadorActual() {
        return ordenTurnos.peekFirst();
    }

    public Jugador getRival() {
        return ordenTurnos.peekLast();
    }

    public Jugador[] getJugadores() {
        return new Jugador[] { jugadores[0], jugadores[1] };
    }

    public int[] getTurnosJugados() {
        return new int[] {
            turnosJugados.getOrDefault(jugadores[0], 0),
            turnosJugados.getOrDefault(jugadores[1], 0)
        };
    }

    public int getIndiceActual() {
        return indiceDe(getJugadorActual());
    }

    public int indiceDe(Jugador jugador) {
        if (jugador == jugadores[0]) return 0;
        if (jugador == jugadores[1]) return 1;
        return -1;
    }

    public int getTurno() {
        return turno;
    }

    public boolean isTurnoEnCurso() {
        return turnoEnCurso;
    }

    public boolean hayGanador() {
        return ganador != null;
    }

    public Jugador getGanador() {
        return ganador;
    }

    //Condicion de victoria, lista para mostrar en el mensaje final.
    public String getMotivo() {
        return motivo;
    }

    public int getPremiosParaGanar() {
        return PREMIOS_PARA_GANAR;
    }

    // Preparacion inicial: el CONTROLADOR le pregunta al jugador y llama a estos metodos.

    //Reparte la mano inicial (con mulligan).
    public void repartirManoInicial(Jugador j) {
        int mulligans = j.repartirManoInicial();
        if (mulligans > 0) {
            anunciar(j.getNombre() + " hizo " + mulligans + " mulligans por no tener Pokemon basico.");
        }
    }

    //Solo los Pokemon basicos pueden salir de la mano al campo (RF8).
    public List<ClasePokemon> getBasicosEnMano(Jugador j) {
        List<ClasePokemon> lista = new ArrayList<>();
        for (ClaseCarta c : j.getMano()) {
            if (c instanceof ClasePokemon p && p.esBasico()) lista.add(p);
        }
        return lista;
    }

    public void colocarActivoInicial(Jugador j, ClasePokemon p)throws AccionNoPermitidaException {
        validarBasicoEnMano(j, p);
        j.colocarActivo(p);
    }

    public boolean puedeColocarMasEnBancoInicial(Jugador j) {
        return j.getBanco().size() < MAX_BANCO && !getBasicosEnMano(j).isEmpty();
    }

    public void colocarEnBancoInicial(Jugador j, ClasePokemon p)throws AccionNoPermitidaException {
        validarBasicoEnMano(j, p);
        j.colocarEnBanco(p);
    }

    private void validarBasicoEnMano(Jugador j, ClasePokemon p) throws AccionNoPermitidaException {
        if (p == null || !p.esBasico() || !j.getMano().contains(p)) {
            throw new AccionNoPermitidaException("Debe ser un Pokemon basico de la mano.");
        }
    }

    public void iniciarTurno() {
        comenzarTurno();
    }

    public void comenzarTurno() {
        if (ganador != null || turnoEnCurso) return;

        Jugador actual = getJugadorActual();
        turno++;
        turnosJugados.merge(actual, 1, Integer::sum);
        turnoEnCurso = true;

        actual.iniciarTurno();

        // Un Pokemon solo puede evolucionar si ya estaba en juego al empezar el turno,
        // y nadie evoluciona en su primer turno.
        if (turnosJugados.getOrDefault(actual, 0) >= 2) {
            for (ClasePokemon p : actual.getPokemonEnJuego()) {
                p.habilitarEvolucion();
            }
        }

        if (!actual.robar()) {
            turnoEnCurso = false;
            terminar(getRival(), actual.getNombre() + " no tiene cartas para robar");
            return;
        }
        anunciar("- Turno " + turno + ": " + actual.getNombre() + " -");
    }

    public Resultado validarPasarTurno() {
        return validarTurnoActivo();
    }

    public void pasarTurno() throws AccionNoPermitidaException {
        exigir(validarPasarTurno());
        anunciar(getJugadorActual().getNombre() + " pasa el turno.");
        cerrarTurno();
    }

    private void cerrarTurno() {
        turnoEnCurso = false;
        //El que acaba de jugar pasa al final
        ordenTurnos.addLast(ordenTurnos.removeFirst());
    }

    // Accion: adjuntar energia

    public Resultado validarAdjuntarEnergia(){
        Resultado r = validarTurnoActivo();
        if (!r.exito()) return r;
        if (!getJugadorActual().isEnergiaDisponible()) {
            return error("Ya usaste la energia de este turno.");
        }
        return ok();
}

    public Resultado puedeAdjuntarEnergia() {
        return validarAdjuntarEnergia();
    }

    public void adjuntarEnergia(ClasePokemon destino) throws AccionNoPermitidaException {
        exigir(validarAdjuntarEnergia());
        Jugador j = getJugadorActual();
        if (destino == null || !j.getPokemonEnJuego().contains(destino)) {
            throw new AccionNoPermitidaException("Elige uno de tus Pokemon en juego.");
        }
        ClaseTipo tipo = j.getZonaEnergia();
        j.adjuntarEnergia(destino);
        anunciar("Energia " + tipo.getSimbolo() + " adjuntada a " + destino.getNombre() + ".");
    }

    // Accion: jugar carta de entrenador

    public Resultado validarJugarEntrenador(CartaEntrenador carta) {
        Resultado r = validarTurnoActivo();
        if (!r.exito()) return r;
        Jugador j = getJugadorActual();
        if (carta == null || !j.getMano().contains(carta)) {
            return error("Esa carta no esta en tu mano.");
        }
        if (carta instanceof Soporte && j.isSoporteJugado()) {
            return error("Solo puedes jugar 1 carta de Soporte por turno.");
        }
        if (carta.requiereObjetivo() && carta.getObjetivos(j).isEmpty()) {
            return error("No tienes un Pokemon valido en juego para usar " + carta.getNombre() + ".");
        }
        return ok();
    }

    //objetivo: el Pokemon que eligio el jugador (null si la carta no necesita uno).
        public void jugarEntrenador(CartaEntrenador carta, ClasePokemon objetivo)
            throws AccionNoPermitidaException {
        exigir(validarJugarEntrenador(carta));
        Jugador j = getJugadorActual();
        if (carta.requiereObjetivo() && !carta.getObjetivos(j).contains(objetivo)) {
            throw new AccionNoPermitidaException("Elige un Pokemon valido para " + carta.getNombre() + ".");
        }

        j.quitarDeMano(carta);
        if (!carta.activar(j, this, objetivo)) {          // <-- ojo: lleva "!"
            j.agregarAMano(carta);
            throw new AccionNoPermitidaException("No puedes usar " + carta.getNombre() + " ahora.");
        }
        j.descartar(carta);
        if (carta instanceof Soporte) j.marcarSoporteJugado();
    }
    // Accion: colocar Pokemon basico en el banco
    public Resultado validarColocarEnBanco() {
        Resultado r = validarTurnoActivo();
        if (!r.exito()) return r;
        Jugador j = getJugadorActual();
        if (j.getBanco().size() >= MAX_BANCO) {
            return error("Tu banco esta lleno.");
        }
        if (getBasicosEnMano(j).isEmpty()) {
            return error("No tienes Pokemon basicos en la mano.");
        }
        return ok();
    }

    public void colocarEnBanco(ClasePokemon pokemon) throws AccionNoPermitidaException {
        exigir(validarColocarEnBanco());
        Jugador j = getJugadorActual();
        if (pokemon == null || !j.getMano().contains(pokemon)) {
            throw new AccionNoPermitidaException("Esa carta no esta en tu mano.");
        }
        if (!pokemon.esBasico()) {
            throw new AccionNoPermitidaException(pokemon.getNombre() + " es una evolucion: solo entra en juego evolucionando.");
        }
        j.colocarEnBanco(pokemon);
        anunciar(pokemon.getNombre() + " pasa al banco de " + j.getNombre() + ".");
    }

    // Accion: evolucionar Pokemon

    //Pokemon en juego sobre los que se puede colocar esta carta de evolucion en este momento.
    public List<ClasePokemon> getObjetivosEvolucion(ClaseEvolucion carta) {
        List<ClasePokemon> objetivos = new ArrayList<>();
        for (ClasePokemon p : getJugadorActual().getPokemonEnJuego()) {
            if (p.getNombre().equals(carta.getEvolucionaDe()) && p.isListoParaEvolucionar()) {
                objetivos.add(p);
            }
        }
        return objetivos;
    }

    //Para habilitar el boton "Evolucionar Pokemon": hay alguna evolucion en mano que se pueda usar.
    public Resultado validarEvolucionar() {
        Resultado r = validarTurnoActivo();
        if (!r.exito()) return r;
        if (turnosJugados.getOrDefault(getJugadorActual(), 0) == 1) {
            return error("No puedes evolucionar en tu primer turno.");
        }
        boolean hayEvolucionEnMano = false;
        for (ClaseCarta c : getJugadorActual().getMano()) {
            if (c instanceof ClaseEvolucion e) {
                hayEvolucionEnMano = true;
                if (!getObjetivosEvolucion(e).isEmpty()) return ok();
            }
        }
        if (!hayEvolucionEnMano) {
            return error("No tienes cartas de evolucion en la mano.");
        }
        return error("Ninguna de tus evoluciones puede usarse ahora (el Pokemon base no esta en juego, entro este turno o ya evoluciono).");
    }

    public Resultado validarEvolucion(ClaseEvolucion carta, ClasePokemon objetivo) {
        Resultado r = validarTurnoActivo();
        if (!r.exito()) return r;
        Jugador j = getJugadorActual();
        if (turnosJugados.getOrDefault(j, 0) == 1) {
            return error("No puedes evolucionar en tu primer turno.");
        }
        if (carta == null || !j.getMano().contains(carta)) {
            return error("Esa carta no esta en tu mano.");
        }
        if (objetivo == null || !j.getPokemonEnJuego().contains(objetivo)) {
            return error("Elige uno de tus Pokemon en juego.");
        }
        if (!carta.getEvolucionaDe().equals(objetivo.getNombre())) {
            return error(carta.getNombre() + " solo evoluciona de " + carta.getEvolucionaDe() + ".");
        }
        if (!objetivo.isListoParaEvolucionar()) {
            return error(objetivo.getNombre() + " no puede evolucionar este turno (entro en juego o ya evoluciono).");
        }
        return ok();
    }

    public void evolucionar(ClaseEvolucion carta, ClasePokemon objetivo) throws AccionNoPermitidaException {
        exigir(validarEvolucion(carta, objetivo));
        Jugador j = getJugadorActual();
        carta.heredarEstado(objetivo);          // conserva energias y dano, PS segun la evolucion
        j.quitarDeMano(carta);
        j.reemplazarPokemon(objetivo, carta);   // ocupa el lugar (activo o banco) del Pokemon base
        anunciar(objetivo.getNombre() + " evoluciona a " + carta.getNombre()
                + " (" + carta.getPsActual() + "/" + carta.getPsMax() + " PS).");
    }

    // Accion: retirar Pokemon activo

    public Resultado validarRetirarActivo() {
        return validarRetirar();
    }

    public void retirarActivo(int indiceBanco) throws AccionNoPermitidaException {
        retirar(indiceBanco);
    }

    public Resultado validarRetirar() {
        Resultado r = validarTurnoActivo();
        if (!r.exito()) return r;
        Jugador j = getJugadorActual();
        if (j.getBanco().isEmpty()) {
            return error("No tienes Pokemon en el banco.");
        }
        if (!j.puedeRetirar()) {
            return error("Necesitas " + j.getCostoRetiradaEfectivo() + " energia(s) adjunta(s) para retirar a "
                    + j.getActivo().getNombre() + ".");
        }
        return ok();
    }

    public void retirar(int indiceBanco) throws AccionNoPermitidaException {
        exigir(validarRetirar());
        Jugador j = getJugadorActual();
        if (indiceBanco < 0 || indiceBanco >= j.getBanco().size()) {
            throw new AccionNoPermitidaException("Elige un Pokemon de tu banco.");
        }
        String saliente = j.getActivo().getNombre();
        int costo = j.getCostoRetiradaEfectivo();
        j.retirarActivo(indiceBanco);
        anunciar(saliente + " se retira (costo " + costo + ") y " + j.getActivo().getNombre()
                + " pasa a ser el activo.");
    }

    // Accion: atacar

    //Para habilitar el boton "Atacar" (antes de elegir cual ataque).
    public List<ClaseAtaque> getAtaquesDisponibles() {
        List<ClaseAtaque> disponibles = new ArrayList<>();
        ClasePokemon activo = getJugadorActual().getActivo();
        if (activo == null) return disponibles;
        for (ClaseAtaque ataque : activo.getAtaques()) {
            if (activo.puedeAtacar(ataque)) {
                disponibles.add(ataque);
            }
        }
        return disponibles;
    }

    public Resultado validarAtacar() {
        Resultado r = validarTurnoActivo();
        if (!r.exito()) return r;
        if (turno == 1) {
            return error("El primer jugador no puede atacar en su primer turno.");
        }
        if (getJugadorActual().getActivo() == null) {
            return error("No tienes Pokemon activo.");
        }
        if (getRival().getActivo() == null) {
            return error("El rival no tiene Pokemon activo.");
        }
        return ok();
    }

    //Para habilitar cada ataque en la lista de ataques del Pokemon activo.
    public Resultado validarAtaque(int indiceAtaque) {
        Resultado r = validarAtacar();
        if (!r.exito()) return r;
        ClasePokemon atacante = getJugadorActual().getActivo();
        if (indiceAtaque < 0 || indiceAtaque >= atacante.getAtaques().size()) {
            return error("Elige un ataque valido.");
        }
        ClaseAtaque ataque = atacante.getAtaques().get(indiceAtaque);
        if (!atacante.puedeAtacar(ataque)) {
            return error(atacante.getNombre() + " no tiene la energia necesaria para " + ataque.getNombre() + ".");
        }
        return ok();
    }

    //Ataca con el Pokemon activo. Despues de atacar el turno termina.
    public void atacar(int indiceAtaque) throws AccionNoPermitidaException {
        exigir(validarAtaque(indiceAtaque));
        Jugador j = getJugadorActual();
        Jugador rival = getRival();
        ClasePokemon atacante = j.getActivo();
        ClasePokemon defensor = rival.getActivo();
        ClaseAtaque ataque = atacante.getAtaques().get(indiceAtaque);

        int danio = ataque.getDanioBase();
        boolean debil = defensor.getTipo().esDebilA(atacante.getTipo());
        if (debil) {
            danio += 20;
        }
        defensor.recibirDanio(danio);
        anunciar(atacante.getNombre() + " usa " + ataque.getNombre() + " y hace " + danio
                + " de danio a " + defensor.getNombre() + (debil ? " (es super efectivo, +20)." : "."));

        if (defensor.estaDerrotado()) {
            resolverDerrota(j, rival);
        }
        // si hay que elegir nuevo activo, el turno se cierra cuando el controlador llame elegirNuevoActivo()
        if (ganador == null && pendienteActivo == null) {
            cerrarTurno();
        }
    }

    private void resolverDerrota(Jugador atacante, Jugador defensor) {
        ClasePokemon derrotado = defensor.getActivo();
        int premio = derrotado.getPuntosPremio();
        atacante.sumarPremio(premio);
        defensor.eliminarActivo(); // sale la carta y todas las de su cadena de evolucion
        anunciar(derrotado.getNombre() + " fue derrotado. " + atacante.getNombre()
                + " gana " + premio + " punto(s) de premio.");

        if (atacante.getPuntosPremio() >= PREMIOS_PARA_GANAR) {
            terminar(atacante, "acumulo " + PREMIOS_PARA_GANAR + " puntos de premio");
        } else if (defensor.getBanco().isEmpty()) {
            terminar(atacante, "el rival se quedo sin Pokemon en juego");
        } else {
            pendienteActivo = defensor; // el CONTROLADOR le pregunta cual pasa a activo
        }
    }

    //Jugador que debe elegir su nuevo Pokemon activo (null si nadie tiene que elegir).
    public Jugador getJugadorPendienteActivo() {
        return pendienteActivo;
    }

    public void elegirNuevoActivo(int indiceBanco) throws AccionNoPermitidaException {
        if (pendienteActivo == null) {
            throw new AccionNoPermitidaException("Nadie tiene que elegir un nuevo Pokemon activo.");
        }
        if (indiceBanco < 0 || indiceBanco >= pendienteActivo.getBanco().size()) {
            throw new AccionNoPermitidaException("Elige un Pokemon de tu banco.");
        }
        Jugador defensor = pendienteActivo;
        defensor.promoverDesdeBanco(indiceBanco);
        pendienteActivo = null;
        anunciar(defensor.getNombre() + " pone a " + defensor.getActivo().getNombre() + " como activo.");
        cerrarTurno();
    }

    // Utilidades internas

    private void terminar(Jugador g, String razon) {
        ganador = g;
        motivo = razon;
    }

    public Resultado validarTurnoActivo() {
        if (ganador != null) return error("La partida ya termino.");
        if (!turnoEnCurso) return error("El turno todavia no ha comenzado.");
        if (pendienteActivo != null) return error("Falta elegir el nuevo Pokemon activo.");
        return ok();
    }

    private static void exigir(Resultado r) throws AccionNoPermitidaException {
        if (!r.exito()) {
            throw new AccionNoPermitidaException(r.mensaje());
        }
    }

    private static Resultado ok() {
        return new Resultado(true, "");
    }

    private static Resultado error(String mensaje) {
        return new Resultado(false, mensaje);
    }
}
