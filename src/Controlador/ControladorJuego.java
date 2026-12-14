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
import Modelo.Excepciones.AccionNoPermitidaException;
import Modelo.Excepciones.ArchivoCorruptoException;
import Modelo.Excepciones.ArchivoNoEncontradoException;
import Modelo.Excepciones.CartaDesconocidaException;
import Modelo.Excepciones.MazoInvalidoException;
import Modelo.Excepciones.PersistenciaException;
import Modelo.Persistencia.GestorPersistencia;
import Vista.VistaJuego;
import Vista.VistaJuego.Accion;

import java.util.ArrayList;
import java.util.List;

// CONTROLADOR del MVC.
// Es el intermediario entre la Vista y el Modelo.
// La vista avisa lo que hizo el usuario y este controlador decide que pedirle al modelo.
public class ControladorJuego implements OyentePartida {
    @FunctionalInterface
    private interface AccionModelo {
        void ejecutar() throws AccionNoPermitidaException;
    }

    private final VistaJuego vista;
    private final GestorPersistencia persistencia = new GestorPersistencia();
    private Partida partida;
    private boolean modoConsola;

    public ControladorJuego(VistaJuego vista) {
        this.vista = vista;
        // La vista avisa por estos oyentes; el controlador decide que hacer.
        vista.setOyenteIniciar(this::alIniciar);
        vista.setOyenteContinuar(this::alContinuar);
        vista.setOyenteAccion(this::alAccion);
    }

    public void configurarModoConsola(boolean modoConsola) {
        this.modoConsola = modoConsola;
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
        List<String> opciones = new ArrayList<>();
        opciones.add("Nueva partida");
        opciones.add("Cargar partida guardada (.txt)");
        int eleccion = vista.pedirOpcion("Que deseas hacer?", opciones, true);
        if (eleccion < 0) {
            return;
        }
        if (eleccion == 1) {
            cargarPartidaGuardada();
            return;
        }
        iniciarNuevaPartida();
    }

    private void iniciarNuevaPartida() {
        String nombre1 = vista.getNombre1();
        String nombre2 = vista.getNombre2();

        if (nombre1.isEmpty() || nombre2.isEmpty()) {
            vista.mostrarError("Los dos entrenadores deben tener nombre");
            return;
        }

        Mazo mazo1 = obtenerMazo(nombre1, vista.getMazo1() + 1);
        if (mazo1 == null) return;

        Mazo mazo2 = obtenerMazo(nombre2, vista.getMazo2() + 1);
        if (mazo2 == null) return;

        try {
            iniciarPartida(new Jugador(nombre1, mazo1), new Jugador(nombre2, mazo2));
        } catch (AccionNoPermitidaException e) {
            vista.mostrarError("No se pudo preparar la partida: " + e.getMessage());
        }
    }

    /**
     * Obtiene un mazo para el jugador. Permite usar un mazo predefinido,
     * cargarlo desde archivo o guardar un mazo predefinido en archivo.
     * Retorna null si el usuario cancela o hay un error que impide continuar.
     */
    private Mazo obtenerMazo(String nombreJugador, int opcionPredefinida) {
        while (true) {
            List<String> opciones = new ArrayList<>();
            opciones.add("Usar mazo seleccionado: " + nombreMazoPredefinido(opcionPredefinida));
            opciones.add("Cargar mazo desde archivo (.txt)");
            opciones.add("Guardar mazo predefinido en archivo (.txt)");

            int eleccion = vista.pedirOpcion(nombreJugador + ": como deseas obtener tu mazo?", opciones, true);
            if (eleccion < 0) {
                vista.mostrarError("Inicio cancelado: no se selecciono mazo para " + nombreJugador + ".");
                return null;
            }

            try {
                switch (eleccion) {
                    case 0 -> {
                        Mazo mazo = FabricaCartas.crearMazo(opcionPredefinida);
                        mazo.validar();
                        return mazo;
                    }
                    case 1 -> {
                        String ruta = pedirRuta("Ruta del archivo de mazo para " + nombreJugador);
                        if (ruta == null) {
                            continue;
                        }
                        Mazo mazo = persistencia.cargarMazo(ruta);
                        vista.mostrarInfo("Mazo cargado",
                                "Mazo cargado para " + nombreJugador + " desde:\n" + ruta);
                        return mazo;
                    }
                    case 2 -> guardarMazoPredefinido();
                    default -> vista.mostrarError("Opcion invalida.");
                }
            } catch (MazoInvalidoException e) {
                vista.mostrarError("Mazo invalido: " + e.getMessage());
            } catch (ArchivoNoEncontradoException e) {
                vista.mostrarError("Archivo no encontrado: " + e.getMessage());
            } catch (ArchivoCorruptoException e) {
                vista.mostrarError("Archivo invalido/corrupto: " + e.getMessage());
            } catch (PersistenciaException e) {
                vista.mostrarError("Error de archivo: " + e.getMessage());
            } catch (CartaDesconocidaException e) {
                vista.mostrarError("El mazo tiene una carta desconocida: " + e.getMessage());
            }
        }
    }

    private void guardarMazoPredefinido() throws MazoInvalidoException, PersistenciaException, CartaDesconocidaException {
        String[] nombres = FabricaCartas.nombresMazos();
        List<String> opciones = new ArrayList<>();
        for (String n : nombres) {
            opciones.add(n);
        }
        int elegido = vista.pedirOpcion("Que mazo predefinido deseas guardar?", opciones, true);
        if (elegido < 0) {
            return;
        }
        Mazo mazo = FabricaCartas.crearMazo(elegido + 1);
        String ruta = vista.pedirTexto("Ruta donde guardar el mazo (ej: ejemplos/mi_mazo.txt)");
        if (ruta == null || ruta.isBlank()) {
            vista.mostrarError("No se indico una ruta para guardar el mazo.");
            return;
        }
        persistencia.guardarMazo(mazo, nombres[elegido], ruta.trim());
        vista.mostrarInfo("Mazo guardado", "Mazo guardado correctamente en:\n" + ruta.trim());
    }

    private String pedirRuta(String mensaje) {
        String ruta = vista.pedirTexto(mensaje);
        if (ruta == null || ruta.isBlank()) {
            vista.mostrarError("No se indico una ruta de archivo.");
            return null;
        }
        return ruta.trim();
    }

    private String nombreMazoPredefinido(int opcion) {
        String[] nombres = FabricaCartas.nombresMazos();
        int indice = opcion - 1;
        if (indice < 0 || indice >= nombres.length) {
            return "Mazo predefinido";
        }
        return nombres[indice];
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

    private void cargarPartidaGuardada() {
        while (true) {
            List<String> opciones = new ArrayList<>();
            for (int slot = 1; slot <= GestorPersistencia.MAX_SLOTS_PARTIDA; slot++) {
                opciones.add(etiquetaSlot(slot));
            }
            opciones.add("Cargar desde otra ruta (.txt)");
            opciones.add("Eliminar una partida guardada");

            int eleccion = vista.pedirOpcion("Cargar partida guardada", opciones, true);
            if (eleccion < 0) {
                return;
            }
            try {
                if (eleccion < GestorPersistencia.MAX_SLOTS_PARTIDA) {
                    int slot = eleccion + 1;
                    if (!persistencia.existePartidaSlot(slot)) {
                        vista.mostrarError("El slot " + slot + " esta vacio.\nRuta esperada: " + persistencia.rutaSlotPartida(slot));
                        continue;
                    }
                    Partida cargada = persistencia.cargarPartidaSlot(slot);
                    aplicarPartidaCargada(cargada, persistencia.rutaSlotPartida(slot).toString());
                    return;
                }

                if (eleccion == GestorPersistencia.MAX_SLOTS_PARTIDA) {
                    String ruta = pedirRuta("Ruta del archivo de partida guardada (ej: ejemplos/partida_slot_1.txt)");
                    if (ruta == null) {
                        continue;
                    }
                    Partida cargada = persistencia.cargarPartida(ruta);
                    aplicarPartidaCargada(cargada, ruta);
                    return;
                }

                eliminarPartidaGuardada();
            } catch (MazoInvalidoException e) {
                vista.mostrarError("Mazo invalido en la partida: " + e.getMessage());
            } catch (ArchivoNoEncontradoException e) {
                vista.mostrarError("Archivo no encontrado: " + e.getMessage());
            } catch (ArchivoCorruptoException e) {
                vista.mostrarError("Archivo de partida invalido/corrupto: " + e.getMessage());
            } catch (PersistenciaException e) {
                vista.mostrarError("No se pudo cargar la partida: " + e.getMessage());
            } catch (RuntimeException e) {
                vista.mostrarError("No se pudo cargar la partida: el archivo esta corrupto o incompleto.");
            }
        }
    }

    private void aplicarPartidaCargada(Partida cargada, String origen) {
        partida = cargada;
        partida.agregarOyente(this);
        vista.limpiarLog();
        vista.agregarLog("Partida cargada desde: " + origen);
        vista.agregarLog("Duelo: " + partida.getJugadores()[0].getNombre() + " vs " + partida.getJugadores()[1].getNombre());
        vista.mostrarInfo("Partida cargada", "La partida se cargo correctamente.\nTurno actual: " + partida.getJugadorActual().getNombre());
        reanudarPartidaCargada();
    }

    private void reanudarPartidaCargada() {
        if (partida.hayGanador()) {
            anunciarFin();
            return;
        }
        if (partida.getJugadorPendienteActivo() != null) {
            refrescar();
            vista.mostrarTablero();
            resolverNuevoActivoPendiente();
            if (partida.hayGanador()) {
                refrescar();
                anunciarFin();
            } else {
                siguienteTurno();
            }
            return;
        }
        if (partida.isTurnoEnCurso()) {
            refrescar();
            vista.mostrarTablero();
            if (partida.getGanador() != null) {
                anunciarFin();
            }
        } else {
            siguienteTurno();
        }
    }

    private void guardarPartidaActual() {
        if (partida == null) {
            vista.mostrarError("No hay una partida en curso para guardar.");
            return;
        }
        if (partida.hayGanador()) {
            vista.mostrarError("La partida ya termino; no se puede guardar.");
            return;
        }
        try {
            while (true) {
                List<String> opciones = new ArrayList<>();
                for (int slot = 1; slot <= GestorPersistencia.MAX_SLOTS_PARTIDA; slot++) {
                    opciones.add(etiquetaSlot(slot));
                }
                opciones.add("Guardar en otra ruta (.txt)");
                opciones.add("Eliminar una partida guardada");

                int eleccion = vista.pedirOpcion("Guardar partida", opciones, true);
                if (eleccion < 0) {
                    return;
                }

                if (eleccion == GestorPersistencia.MAX_SLOTS_PARTIDA) {
                    String ruta = pedirRuta("Ruta donde guardar la partida (ej: ejemplos/partida_slot_1.txt)");
                    if (ruta == null) {
                        return;
                    }
                    persistencia.guardarPartida(partida, ruta);
                    vista.mostrarInfo("Partida guardada", "La partida se guardo correctamente en:\n" + ruta);
                    vista.agregarLog("Partida guardada en: " + ruta);
                    return;
                }

                if (eleccion == GestorPersistencia.MAX_SLOTS_PARTIDA + 1) {
                    eliminarPartidaGuardada();
                    continue;
                }

                int slot = eleccion + 1;
                if (persistencia.existePartidaSlot(slot)) {
                    int confirmar = vista.pedirOpcion(
                            "El slot " + slot + " ya tiene una partida guardada. Quieres sobrescribirla?",
                            List.of("Sobrescribir slot " + slot, "Cancelar"), true);
                    if (confirmar != 0) {
                        continue;
                    }
                }
                persistencia.guardarPartidaSlot(partida, slot);
                String ruta = persistencia.rutaSlotPartida(slot).toString();
                vista.mostrarInfo("Partida guardada", "La partida se guardo correctamente en el slot " + slot + ".\n" + ruta);
                vista.agregarLog("Partida guardada en slot " + slot + ": " + ruta);
                return;
            }
        } catch (ArchivoCorruptoException e) {
            vista.mostrarError("No se puede guardar: " + e.getMessage());
        } catch (PersistenciaException e) {
            vista.mostrarError("No se pudo guardar la partida: " + e.getMessage());
        }
    }

    private void eliminarPartidaGuardada() throws PersistenciaException {
        List<String> opciones = new ArrayList<>();
        List<Integer> slotsConPartida = new ArrayList<>();
        for (int slot = 1; slot <= GestorPersistencia.MAX_SLOTS_PARTIDA; slot++) {
            if (persistencia.existePartidaSlot(slot)) {
                opciones.add("Eliminar slot " + slot);
                slotsConPartida.add(slot);
            }
        }
        if (opciones.isEmpty()) {
            vista.mostrarError("No hay partidas guardadas para eliminar.");
            return;
        }
        int elegido = vista.pedirOpcion("Que partida guardada deseas eliminar?", opciones, true);
        if (elegido < 0) {
            return;
        }
        int slot = slotsConPartida.get(elegido);
        int confirmar = vista.pedirOpcion("Eliminar la partida del slot " + slot + "?", List.of("Eliminar slot " + slot, "Cancelar"), true);
        if (confirmar != 0) {
            return;
        }
        persistencia.eliminarPartidaSlot(slot);
        vista.mostrarInfo("Partida eliminada", "Se elimino la partida guardada del slot " + slot + ".");
        vista.agregarLog("Se elimino la partida guardada del slot " + slot + ".");
    }

    private String etiquetaSlot(int slot) {
        try {
            if (persistencia.existePartidaSlot(slot)) {
                return "Slot " + slot + " - ocupada (" + persistencia.rutaSlotPartida(slot).getFileName() + ")";
            }
            return "Slot " + slot + " - vacio";
        } catch (PersistenciaException e) {
            return "Slot " + slot;
        }
    }

    // Cada jugador prepara su campo por separado para no ver la mano del otro.
    private void prepararJugador(Jugador j, Jugador rival) throws AccionNoPermitidaException {
        vista.mostrarInfo("Preparacion", j.getNombre() + ", prepara tu campo. Que "
                + rival.getNombre() + " no mire la pantalla");
        partida.repartirManoInicial(j);

        List<ClasePokemon> basicos = partida.getBasicosEnMano(j);
        if (basicos.isEmpty()) {
            throw new AccionNoPermitidaException(j.getNombre() + " no tiene Pokemon basicos en la mano.");
        }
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
        if (partida != null && !partida.isTurnoEnCurso()) {
            partida.iniciarTurno();
        }
        refrescar();
        vista.mostrarTablero();
        if (partida.getGanador() != null) {
            anunciarFin();
        }
    }

    // Acciones del tablero

    private void alAccion(Accion accion) {
        if (accion == Accion.GUARDAR) {
            guardarPartidaActual();
            if (partida != null && partida.isTurnoEnCurso() && partida.getGanador() == null) {
                refrescar();
            }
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
            default -> { }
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
            vista.mostrarError("No hay ningun Pokemon en juego que pueda evolucionar con " + evolucion.getNombre());
            return;
        }
        int i = vista.pedirOpcion("A que Pokemon evolucionas con " + evolucion.getNombre() + "?",
                etiquetas(objetivos), true);
        if (i < 0) return;
        ClasePokemon objetivo = objetivos.get(i);
        ejecutar(() -> partida.evolucionar(evolucion, objetivo));
    }

    private void alRetirar() {
        List<ClasePokemon> banco = partida.getJugadorActual().getBanco();
        int i = vista.pedirOpcion("Que Pokemon del banco pasa a ser activo?", etiquetas(banco), true);
        if (i < 0) return;
        ejecutar(() -> partida.retirarActivo(i));
    }

    private void alAtacar() {
        List<ClaseAtaque> ataques = partida.getAtaquesDisponibles();
        if (ataques.isEmpty()) {
            vista.mostrarError("No hay ataques disponibles");
            return;
        }
        List<String> opciones = new ArrayList<>();
        for (ClaseAtaque a : ataques) {
            opciones.add(a.getNombre() + " (" + a.getDanioBase() + " dano, costo " + a.getCosto() + ")");
        }
        int i = vista.pedirOpcion("Elige un ataque", opciones, true);
        if (i < 0) return;
        ejecutar(() -> partida.atacar(i));
    }

    // Ejecuta una accion del modelo y actualiza la pantalla segun el resultado.

    private void ejecutar(AccionModelo accion) {
        try {
            accion.ejecutar();
        } catch (AccionNoPermitidaException e) {
            vista.mostrarError(e.getMessage());
            return;
        }
        despuesDeAccion();
    }

    private void despuesDeAccion() {
        if (partida.getJugadorPendienteActivo() != null) {
            resolverNuevoActivoPendiente();
        }
        if (partida.getGanador() != null) {
            refrescar();
            anunciarFin();
        } else if (!partida.isTurnoEnCurso()) {
            siguienteTurno();
        } else {
            refrescar();
        }
    }

    // Despues de un KO el jugador debe elegir el nuevo activo.
    private void resolverNuevoActivoPendiente() {
        Jugador j = partida.getJugadorPendienteActivo();
        if (j == null) return;
        List<ClasePokemon> banco = j.getBanco();
        if (banco.isEmpty()) {
            return; // la partida ya marco al ganador
        }
        int i = vista.pedirOpcion(j.getNombre() + ", tu Pokemon activo cayo. Elige el nuevo activo",
                etiquetas(banco), false);
        try {
            partida.elegirNuevoActivo(i < 0 ? 0 : i);
        } catch (AccionNoPermitidaException e) {
            vista.mostrarError(e.getMessage());
        }
    }

    // Refresca tablero y habilita o deshabilita botones segun el estado real.
    private void refrescar() {
        vista.pintarTablero(partida.getJugadorActual(), partida.getRival(),
                partida.getTurno(), partida.getPremiosParaGanar());
        configurar(Accion.ENERGIA, partida.puedeAdjuntarEnergia());
        configurar(Accion.BANCO, partida.validarColocarEnBanco());
        configurar(Accion.RETIRAR, partida.validarRetirarActivo());
        configurar(Accion.ATACAR, partida.validarAtacar());
        configurar(Accion.PASAR, partida.validarPasarTurno());
        configurar(Accion.ENTRENADOR, tieneEntrenadorJugable());
        configurar(Accion.EVOLUCIONAR, tieneEvolucionJugable());
        vista.configurarAccion(Accion.GUARDAR, true, null);
    }

    private void configurar(Accion accion, Partida.Resultado r) {
        vista.configurarAccion(accion, r.exito(), r.mensaje());
    }

    private Partida.Resultado tieneEntrenadorJugable() {
        Partida.Resultado base = partida.validarTurnoActivo();
        if (!base.exito()) return base;
        for (ClaseCarta c : partida.getJugadorActual().getMano()) {
            if (c instanceof CartaEntrenador e && partida.validarJugarEntrenador(e).exito()) {
                return new Partida.Resultado(true, null);
            }
        }
        return new Partida.Resultado(false, "No tienes una carta de entrenador que puedas jugar ahora");
    }

    private Partida.Resultado tieneEvolucionJugable() {
        Partida.Resultado base = partida.validarTurnoActivo();
        if (!base.exito()) return base;
        for (ClaseCarta c : partida.getJugadorActual().getMano()) {
            if (c instanceof ClaseEvolucion e && !partida.getObjetivosEvolucion(e).isEmpty()) {
                return new Partida.Resultado(true, null);
            }
        }
        return new Partida.Resultado(false, "No tienes una evolucion jugable en este momento");
    }

    private void anunciarFin() {
        Jugador ganador = partida.getGanador();
        vista.agregarLog(ganador.getNombre() + " gana la partida (" + partida.getMotivo() + ")");
        vista.anunciarGanador(ganador, partida.getMotivo());

        // En consola se pregunta en texto; en GUI se mantiene el flujo por pantallas.
        if (modoConsola) {
            if (vista.preguntarOtraPartida()) {
                vista.limpiarLog();
                vista.mostrarInicio();
            } else {
                vista.cerrar();
            }
            return;
        }

        if (vista.preguntarOtraPartida()) {
            vista.limpiarLog();
            vista.mostrarInicio();
        } else {
            vista.cerrar();
        }
    }

    // Ayudas para no repetir conversiones de listas.

    private ClaseCarta cartaSeleccionada() {
        int i = vista.getIndiceCartaSeleccionada();
        List<ClaseCarta> mano = partida.getJugadorActual().getMano();
        if (i < 0 || i >= mano.size()) return null;
        return mano.get(i);
    }

    private static List<String> nombres(List<ClasePokemon> pokemons) {
        List<String> res = new ArrayList<>();
        for (ClasePokemon p : pokemons) res.add(p.getNombre());
        return res;
    }

    private static List<String> etiquetas(List<ClasePokemon> pokemons) {
        List<String> res = new ArrayList<>();
        for (ClasePokemon p : pokemons) res.add(p.resumen());
        return res;
    }
}
