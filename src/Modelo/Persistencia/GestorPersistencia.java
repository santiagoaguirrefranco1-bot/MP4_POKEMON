package Modelo.Persistencia;

import Modelo.ClaseCarta;
import Modelo.ClasePokemon;
import Modelo.ClaseTipo;
import Modelo.FabricaCartas;
import Modelo.Jugador;
import Modelo.Mazo;
import Modelo.Partida;
import Modelo.Excepciones.ArchivoCorruptoException;
import Modelo.Excepciones.ArchivoNoEncontradoException;
import Modelo.Excepciones.CartaDesconocidaException;
import Modelo.Excepciones.MazoInvalidoException;
import Modelo.Excepciones.PersistenciaException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Unico componente que lee y escribe archivos del juego (RF1).
 * No pertenece a la vista: el controlador lo usa y maneja sus excepciones.
 */
public class GestorPersistencia {
    public static final String FORMATO_MAZO = "MAZO_TCG_V1";
    public static final String FORMATO_PARTIDA = "PARTIDA_TCG_V1";
    public static final String CARPETA_PARTIDAS = "ejemplos";
    public static final int MAX_SLOTS_PARTIDA = 4;

    // Nombres validos para validar rapido al cargar (Set: busqueda O(1)).
    private static final Set<String> NOMBRES_CARTAS_VALIDAS = new HashSet<>(Arrays.asList(
            "Pikachu", "Charmander", "Squirtle", "Jigglypuff", "Magikarp", "Snorlax",
            "Mewtwo ex", "Zapdos ex", "Moltres ex", "Articuno ex",
            "Raichu", "Charmeleon", "Charizard", "Wartortle", "Blastoise", "Wigglytuff", "Gyarados",
            "Investigacion del Profesor", "Pocion", "Poke Ball", "Poke ball", "Turbo Velocidad", "Misty"
    ));

    public Mazo cargarMazo(String ruta)
            throws PersistenciaException, ArchivoCorruptoException, MazoInvalidoException {
        Path path = rutaAPath(ruta);
        List<String> lineas = leerLineas(path);

        boolean formatoValido = false;
        boolean leyendoCartas = false;
        List<ClaseCarta> cartas = new ArrayList<>();

        for (int i = 0; i < lineas.size(); i++) {
            String linea = lineas.get(i).trim();
            if (linea.isEmpty() || linea.startsWith("#")) {
                continue;
            }

            if (linea.startsWith("FORMATO=")) {
                String formato = linea.substring("FORMATO=".length()).trim();
                if (!FORMATO_MAZO.equals(formato)) {
                    throw new ArchivoCorruptoException(
                            "Formato de mazo no soportado: '" + formato + "'. Se esperaba " + FORMATO_MAZO + ".");
                }
                formatoValido = true;
                continue;
            }

            if (linea.startsWith("NOMBRE=")) {
                continue; // informativo
            }

            if (linea.equals("CARTAS")) {
                leyendoCartas = true;
                continue;
            }

            // Compatibilidad: si no aparece la seccion CARTAS, aceptamos lineas con nombre de carta.
            if (!leyendoCartas && !linea.contains("=")) {
                leyendoCartas = true;
            }

            if (leyendoCartas) {
                cartas.add(crearCartaDesdeArchivo(linea, i + 1, path));
            } else {
                throw new ArchivoCorruptoException(
                        "Linea no reconocida en " + path.getFileName() + " (linea " + (i + 1) + "): " + linea);
            }
        }

        if (!formatoValido) {
            throw new ArchivoCorruptoException(
                    "El archivo " + path.getFileName() + " no indica FORMATO=" + FORMATO_MAZO + ".");
        }
        if (cartas.isEmpty()) {
            throw new ArchivoCorruptoException(
                    "El archivo " + path.getFileName() + " no contiene cartas.");
        }

        Mazo mazo = new Mazo(cartas);
        validarMazo(mazo, path.getFileName().toString());
        return mazo;
    }

    public void guardarMazo(Mazo mazo, String nombreMazo, String ruta)
            throws PersistenciaException, MazoInvalidoException {
        if (mazo == null) {
            throw new MazoInvalidoException("No hay un mazo para guardar.");
        }
        validarMazo(mazo, nombreMazo != null ? nombreMazo : "mazo");

        Path path = rutaAPath(ruta);
        List<String> lineas = new ArrayList<>();
        lineas.add("FORMATO=" + FORMATO_MAZO);
        lineas.add("NOMBRE=" + (nombreMazo == null || nombreMazo.isBlank() ? "Mazo" : nombreMazo.trim()));
        lineas.add("CARTAS");
        for (ClaseCarta carta : mazo.getCartas()) {
            lineas.add(carta.getNombre());
        }
        escribirLineas(path, lineas);
    }

    public void validarMazo(Mazo mazo, String nombreMazo) throws MazoInvalidoException {
        if (mazo == null) {
            throw new MazoInvalidoException("El mazo '" + nombreMazo + "' no existe.");
        }
        // Reusa la validacion de dominio del mazo.
        mazo.validar();
    }

    // ---------------- Partida ----------------

    public void guardarPartida(Partida partida, String ruta)
            throws PersistenciaException, ArchivoCorruptoException {
        if (partida == null) {
            throw new ArchivoCorruptoException("No hay una partida para guardar.");
        }
        if (partida.hayGanador()) {
            throw new ArchivoCorruptoException("No se puede guardar una partida que ya termino.");
        }
        Path path = rutaAPath(ruta);
        List<String> lineas = new ArrayList<>();
        lineas.add("FORMATO=" + FORMATO_PARTIDA);
        lineas.add("TURNO=" + partida.getTurno());
        lineas.add("INDICE_ACTUAL=" + partida.getIndiceActual());
        lineas.add("TURNO_EN_CURSO=" + partida.isTurnoEnCurso());
        int[] turnos = partida.getTurnosJugados();
        lineas.add("TURNOS_JUGADOS=" + turnos[0] + "," + turnos[1]);
        lineas.add("PENDIENTE_ACTIVO=" + partida.indiceDe(partida.getJugadorPendienteActivo()));
        lineas.add("GANADOR=" + partida.indiceDe(partida.getGanador()));
        lineas.add("MOTIVO=" + (partida.getMotivo() == null ? "" : partida.getMotivo()));

        for (Jugador j : partida.getJugadores()) {
            lineas.add("[JUGADOR]");
            lineas.add("NOMBRE=" + sanitizar(j.getNombre()));
            lineas.add("PUNTOS_PREMIO=" + j.getPuntosPremio());
            lineas.add("ZONA_ENERGIA=" + (j.getZonaEnergia() == null ? "NINGUNA" : j.getZonaEnergia().name()));
            lineas.add("ENERGIA_DISPONIBLE=" + j.isEnergiaDisponible());
            lineas.add("SOPORTE_JUGADO=" + j.isSoporteJugado());
            lineas.add("REDUCCION_RETIRADA=" + j.getReduccionRetirada());
            lineas.add("ACTIVO=" + serializarPokemon(j.getActivo()));
            for (ClasePokemon banco : j.getBanco()) {
                lineas.add("BANCO=" + serializarPokemon(banco));
            }
            lineas.add("MANO=" + serializarCartas(j.getMano()));
            lineas.add("DESCARTE=" + serializarCartas(j.getDescarte()));
            lineas.add("MAZO=" + serializarCartas(j.getMazo().getCartas()));
            lineas.add("[/JUGADOR]");
        }

        escribirLineas(path, lineas);
    }

    public Path rutaSlotPartida(int slot) throws PersistenciaException {
        if (slot < 1 || slot > MAX_SLOTS_PARTIDA) {
            throw new PersistenciaException("Slot de partida invalido: " + slot + ". Usa un slot entre 1 y " + MAX_SLOTS_PARTIDA + ".");
        }
        return Path.of(CARPETA_PARTIDAS, "partida_slot_" + slot + ".txt");
    }

    public boolean existePartidaSlot(int slot) throws PersistenciaException {
        Path path = rutaSlotPartida(slot);
        return Files.exists(path) && !Files.isDirectory(path);
    }

    public void guardarPartidaSlot(Partida partida, int slot)
            throws PersistenciaException, ArchivoCorruptoException {
        guardarPartida(partida, rutaSlotPartida(slot).toString());
    }

    public Partida cargarPartidaSlot(int slot)
            throws PersistenciaException, ArchivoCorruptoException, MazoInvalidoException {
        Path path = rutaSlotPartida(slot);
        if (!Files.exists(path)) {
            throw new ArchivoNoEncontradoException("No hay partida guardada en el slot " + slot + ".\nRuta esperada: " + path);
        }
        return cargarPartida(path.toString());
    }

    public void eliminarPartidaSlot(int slot) throws PersistenciaException {
        Path path = rutaSlotPartida(slot);
        try {
            if (!Files.exists(path)) {
                throw new ArchivoNoEncontradoException("No hay partida guardada en el slot " + slot + " para eliminar.");
            }
            if (Files.isDirectory(path)) {
                throw new PersistenciaException("La ruta del slot " + slot + " es una carpeta, no un archivo: " + path);
            }
            Files.delete(path);
        } catch (PersistenciaException e) {
            throw e;
        } catch (IOException e) {
            throw new PersistenciaException("No se pudo eliminar la partida del slot " + slot + ": " + e.getMessage(), e);
        }
    }

    public Partida cargarPartida(String ruta)
            throws PersistenciaException, ArchivoCorruptoException, MazoInvalidoException {
        Path path = rutaAPath(ruta);
        List<String> lineas = leerLineas(path);
        if (lineas.isEmpty()) {
            throw new ArchivoCorruptoException("El archivo " + path.getFileName() + " esta vacio.");
        }

        boolean formatoValido = false;
        Integer turno = null;
        Integer indiceActual = null;
        Boolean turnoEnCurso = null;
        int[] turnosJugados = null;
        Integer pendienteActivo = -1;
        Integer ganador = -1;
        String motivo = "";

        List<Jugador> jugadores = new ArrayList<>();
        DatosJugador datos = null;
        boolean enJugador = false;

        for (int i = 0; i < lineas.size(); i++) {
            String raw = lineas.get(i);
            String linea = raw.trim();
            if (linea.isEmpty() || linea.startsWith("#")) continue;

            if (linea.startsWith("FORMATO=")) {
                String formato = valor(linea);
                if (!FORMATO_PARTIDA.equals(formato)) {
                    throw new ArchivoCorruptoException("Formato de partida no soportado: '" + formato + "'.");
                }
                formatoValido = true;
                continue;
            }

            if (linea.equals("[JUGADOR]")) {
                if (enJugador) throw new ArchivoCorruptoException("Bloque [JUGADOR] anidado en linea " + (i + 1) + ".");
                enJugador = true;
                datos = new DatosJugador();
                continue;
            }
            if (linea.equals("[/JUGADOR]")) {
                if (!enJugador || datos == null) {
                    throw new ArchivoCorruptoException("Cierre [/JUGADOR] inesperado en linea " + (i + 1) + ".");
                }
                jugadores.add(construirJugador(datos, path, i + 1));
                datos = null;
                enJugador = false;
                continue;
            }

            if (enJugador) {
                parsearLineaJugador(datos, linea, path, i + 1);
                continue;
            }

            if (linea.startsWith("TURNO=")) {
                turno = parseEntero(valor(linea), "TURNO", path, i + 1);
            } else if (linea.startsWith("INDICE_ACTUAL=")) {
                indiceActual = parseEntero(valor(linea), "INDICE_ACTUAL", path, i + 1);
            } else if (linea.startsWith("TURNO_EN_CURSO=")) {
                turnoEnCurso = parseBoolean(valor(linea), "TURNO_EN_CURSO", path, i + 1);
            } else if (linea.startsWith("TURNOS_JUGADOS=")) {
                turnosJugados = parseTurnosJugados(valor(linea), path, i + 1);
            } else if (linea.startsWith("PENDIENTE_ACTIVO=")) {
                pendienteActivo = parseEntero(valor(linea), "PENDIENTE_ACTIVO", path, i + 1);
            } else if (linea.startsWith("GANADOR=")) {
                ganador = parseEntero(valor(linea), "GANADOR", path, i + 1);
            } else if (linea.startsWith("MOTIVO=")) {
                motivo = valor(linea);
            } else {
                throw new ArchivoCorruptoException("Linea no reconocida en " + path.getFileName() + " (linea " + (i + 1) + "): " + linea);
            }
        }

        if (!formatoValido) {
            throw new ArchivoCorruptoException("El archivo " + path.getFileName() + " no indica FORMATO=" + FORMATO_PARTIDA + ".");
        }
        if (enJugador) {
            throw new ArchivoCorruptoException("Falta cerrar un bloque [JUGADOR] en " + path.getFileName() + ".");
        }
        if (jugadores.size() != 2) {
            throw new ArchivoCorruptoException("La partida debe tener exactamente 2 jugadores y tiene " + jugadores.size() + ".");
        }
        if (turno == null || indiceActual == null || turnoEnCurso == null || turnosJugados == null) {
            throw new ArchivoCorruptoException("La partida guardada esta incompleta (faltan campos de estado).");
        }
        if (indiceActual < 0 || indiceActual > 1) {
            throw new ArchivoCorruptoException("INDICE_ACTUAL invalido en la partida guardada.");
        }
        if (pendienteActivo < -1 || pendienteActivo > 1 || ganador < -1 || ganador > 1) {
            throw new ArchivoCorruptoException("Indice de jugador invalido en la partida guardada.");
        }

        // Validacion minima de estado.
        for (int idx = 0; idx < jugadores.size(); idx++) {
            Jugador j = jugadores.get(idx);
            boolean esPendiente = (pendienteActivo == idx);
            if (j.getActivo() == null && j.getBanco().isEmpty() && ganador == -1) {
                throw new ArchivoCorruptoException("El jugador '" + j.getNombre() + "' no tiene Pokemon en juego.");
            }
            if (j.getActivo() == null && !esPendiente && ganador == -1) {
                throw new ArchivoCorruptoException("El jugador '" + j.getNombre() + "' no tiene Pokemon activo.");
            }
            if (esPendiente && j.getBanco().isEmpty()) {
                throw new ArchivoCorruptoException("La partida indica un activo pendiente pero '" + j.getNombre() + "' no tiene banco.");
            }
        }

        return Partida.restaurar(jugadores.get(0), jugadores.get(1), turno, turnosJugados, indiceActual,
                turnoEnCurso, ganador, motivo, pendienteActivo);
    }

    // ---------------- Internos ----------------

    private static class DatosJugador {
        String nombre;
        Integer puntosPremio;
        String zonaEnergia = "NINGUNA";
        Boolean energiaDisponible;
        Boolean soporteJugado;
        Integer reduccionRetirada;
        String activo = "";
        List<String> banco = new ArrayList<>();
        List<String> mano = new ArrayList<>();
        List<String> descarte = new ArrayList<>();
        List<String> mazo = new ArrayList<>();
    }

    private void parsearLineaJugador(DatosJugador d, String linea, Path path, int nLinea)
            throws ArchivoCorruptoException {
        if (linea.startsWith("NOMBRE=")) d.nombre = valor(linea);
        else if (linea.startsWith("PUNTOS_PREMIO=")) d.puntosPremio = parseEntero(valor(linea), "PUNTOS_PREMIO", path, nLinea);
        else if (linea.startsWith("ZONA_ENERGIA=")) d.zonaEnergia = valor(linea);
        else if (linea.startsWith("ENERGIA_DISPONIBLE=")) d.energiaDisponible = parseBoolean(valor(linea), "ENERGIA_DISPONIBLE", path, nLinea);
        else if (linea.startsWith("SOPORTE_JUGADO=")) d.soporteJugado = parseBoolean(valor(linea), "SOPORTE_JUGADO", path, nLinea);
        else if (linea.startsWith("REDUCCION_RETIRADA=")) d.reduccionRetirada = parseEntero(valor(linea), "REDUCCION_RETIRADA", path, nLinea);
        else if (linea.startsWith("ACTIVO=")) d.activo = valor(linea);
        else if (linea.startsWith("BANCO=")) {
            String v = valor(linea);
            if (!v.isBlank()) d.banco.add(v);
        } else if (linea.startsWith("MANO=")) d.mano = parseLista(valor(linea));
        else if (linea.startsWith("DESCARTE=")) d.descarte = parseLista(valor(linea));
        else if (linea.startsWith("MAZO=")) d.mazo = parseLista(valor(linea));
        else throw new ArchivoCorruptoException("Linea no reconocida en " + path.getFileName() + " (linea " + nLinea + "): " + linea);
    }

    private Jugador construirJugador(DatosJugador d, Path path, int nLinea)
            throws ArchivoCorruptoException, MazoInvalidoException {
        if (d.nombre == null || d.nombre.isBlank()) {
            throw new ArchivoCorruptoException("Falta NOMBRE de jugador en " + path.getFileName() + " (linea " + nLinea + ").");
        }
        if (d.puntosPremio == null || d.energiaDisponible == null || d.soporteJugado == null || d.reduccionRetirada == null) {
            throw new ArchivoCorruptoException("Faltan campos del jugador '" + d.nombre + "' en " + path.getFileName() + ".");
        }
        Mazo mazo = new Mazo(construirCartas(d.mazo, path, nLinea));
        // El mazo de una partida en curso puede tener menos de 20 cartas; no se valida como mazo inicial.
        List<ClaseCarta> mano = construirCartas(d.mano, path, nLinea);
        List<ClaseCarta> descarte = construirCartas(d.descarte, path, nLinea);
        List<ClasePokemon> banco = new ArrayList<>();
        for (String s : d.banco) banco.add(parsePokemon(s, path, nLinea));
        ClasePokemon activo = d.activo == null || d.activo.isBlank() ? null : parsePokemon(d.activo, path, nLinea);
        ClaseTipo zona = parseZonaEnergia(d.zonaEnergia, path, nLinea);
        return Jugador.restaurar(d.nombre.trim(), mazo, mano, descarte, banco, activo, d.puntosPremio, zona,
                d.energiaDisponible, d.soporteJugado, d.reduccionRetirada);
    }

    private List<ClaseCarta> construirCartas(List<String> nombres, Path path, int nLinea)
            throws ArchivoCorruptoException {
        List<ClaseCarta> cartas = new ArrayList<>();
        for (String nombre : nombres) {
            cartas.add(crearCartaDesdeArchivo(nombre, nLinea, path));
        }
        return cartas;
    }

    private String serializarCartas(List<ClaseCarta> cartas) {
        List<String> nombres = new ArrayList<>();
        for (ClaseCarta c : cartas) nombres.add(c.getNombre());
        return String.join(",", nombres);
    }

    private String serializarPokemon(ClasePokemon pokemon) {
        if (pokemon == null) return "";
        List<String> niveles = new ArrayList<>();
        ClasePokemon actual = pokemon;
        while (actual != null) {
            niveles.add(serializarNivelPokemon(actual));
            actual = actual.getAnterior();
        }
        return String.join("|", niveles);
    }

    private String serializarNivelPokemon(ClasePokemon p) {
        List<String> energias = new ArrayList<>();
        for (ClaseTipo e : p.getEnergias()) energias.add(e.name());
        return p.getNombre() + ";" + p.getPsActual() + ";" + (p.isListoParaEvolucionar() ? "1" : "0") + ";" + String.join(":", energias);
    }

    private ClasePokemon parsePokemon(String texto, Path path, int nLinea) throws ArchivoCorruptoException {
        String[] niveles = texto.split("\\|");
        ClasePokemon anterior = null;
        // De abajo hacia arriba para reconstruir la cadena.
        for (int i = niveles.length - 1; i >= 0; i--) {
            String nivel = niveles[i].trim();
            if (nivel.isEmpty()) {
                throw new ArchivoCorruptoException("Pokemon mal formado en " + path.getFileName() + " (linea " + nLinea + ").");
            }
            String[] partes = nivel.split(";", -1);
            if (partes.length < 4) {
                throw new ArchivoCorruptoException("Pokemon mal formado en " + path.getFileName() + " (linea " + nLinea + "): " + nivel);
            }
            String nombre = partes[0].trim();
            ClaseCarta carta = crearCartaDesdeArchivo(nombre, nLinea, path);
            if (!(carta instanceof ClasePokemon pokemon)) {
                throw new ArchivoCorruptoException("La carta '" + nombre + "' no es un Pokemon (linea " + nLinea + ").");
            }
            int psActual = parseEntero(partes[1].trim(), "PS_ACTUAL", path, nLinea);
            boolean listo = parseBoolean01(partes[2].trim(), path, nLinea);
            List<ClaseTipo> energias = parseEnergias(partes[3].trim(), path, nLinea);
            pokemon.restaurarEstado(psActual, energias, listo, anterior);
            anterior = pokemon;
        }
        if (anterior == null) {
            throw new ArchivoCorruptoException("No se pudo reconstruir un Pokemon en " + path.getFileName() + " (linea " + nLinea + ").");
        }
        return anterior;
    }

    private List<ClaseTipo> parseEnergias(String texto, Path path, int nLinea) throws ArchivoCorruptoException {
        List<ClaseTipo> energias = new ArrayList<>();
        if (texto == null || texto.isBlank()) return energias;
        for (String parte : texto.split(":")) {
            String nombre = parte.trim();
            if (nombre.isEmpty()) continue;
            try {
                energias.add(ClaseTipo.valueOf(nombre));
            } catch (IllegalArgumentException e) {
                throw new ArchivoCorruptoException("Tipo de energia desconocido '" + nombre + "' en " + path.getFileName() + " (linea " + nLinea + ").");
            }
        }
        return energias;
    }

    private ClaseTipo parseZonaEnergia(String texto, Path path, int nLinea) throws ArchivoCorruptoException {
        if (texto == null || texto.isBlank() || texto.equals("NINGUNA")) return null;
        try {
            return ClaseTipo.valueOf(texto.trim());
        } catch (IllegalArgumentException e) {
            throw new ArchivoCorruptoException("Zona de energia invalida '" + texto + "' en " + path.getFileName() + " (linea " + nLinea + ").");
        }
    }

    private boolean parseBoolean01(String texto, Path path, int nLinea) throws ArchivoCorruptoException {
        if (texto.equals("1") || texto.equalsIgnoreCase("true")) return true;
        if (texto.equals("0") || texto.equalsIgnoreCase("false")) return false;
        throw new ArchivoCorruptoException("Valor booleano invalido '" + texto + "' en " + path.getFileName() + " (linea " + nLinea + ").");
    }

    private boolean parseBoolean(String texto, String campo, Path path, int nLinea) throws ArchivoCorruptoException {
        if (texto.equalsIgnoreCase("true")) return true;
        if (texto.equalsIgnoreCase("false")) return false;
        throw new ArchivoCorruptoException("Campo " + campo + " invalido en " + path.getFileName() + " (linea " + nLinea + "): " + texto);
    }

    private int parseEntero(String texto, String campo, Path path, int nLinea) throws ArchivoCorruptoException {
        try {
            return Integer.parseInt(texto.trim());
        } catch (NumberFormatException e) {
            throw new ArchivoCorruptoException("Campo " + campo + " invalido en " + path.getFileName() + " (linea " + nLinea + "): " + texto);
        }
    }

    private int[] parseTurnosJugados(String texto, Path path, int nLinea) throws ArchivoCorruptoException {
        String[] partes = texto.split(",");
        if (partes.length != 2) {
            throw new ArchivoCorruptoException("TURNOS_JUGADOS invalido en " + path.getFileName() + " (linea " + nLinea + ").");
        }
        return new int[] {
                parseEntero(partes[0], "TURNOS_JUGADOS", path, nLinea),
                parseEntero(partes[1], "TURNOS_JUGADOS", path, nLinea)
        };
    }

    private List<String> parseLista(String texto) {
        List<String> out = new ArrayList<>();
        if (texto == null || texto.isBlank()) return out;
        for (String parte : texto.split(",")) {
            String v = parte.trim();
            if (!v.isEmpty()) out.add(v);
        }
        return out;
    }

    private String valor(String linea) {
        int idx = linea.indexOf('=');
        return idx < 0 ? "" : linea.substring(idx + 1).trim();
    }

    private String sanitizar(String texto) {
        if (texto == null) return "";
        return texto.replace('\n', ' ').replace('\r', ' ').trim();
    }

    private ClaseCarta crearCartaDesdeArchivo(String nombre, int nLinea, Path path) throws ArchivoCorruptoException {
        String limpio = nombre == null ? "" : nombre.trim();
        if (limpio.isEmpty()) {
            throw new ArchivoCorruptoException("Nombre de carta vacio en " + path.getFileName() + " (linea " + nLinea + ").");
        }
        if (!NOMBRES_CARTAS_VALIDAS.contains(limpio)) {
            throw new ArchivoCorruptoException("Carta desconocida en " + path.getFileName() + " (linea " + nLinea + "): " + limpio);
        }
        try {
            return FabricaCartas.crear(limpio);
        } catch (CartaDesconocidaException e) {
            throw new ArchivoCorruptoException("Carta desconocida en " + path.getFileName() + " (linea " + nLinea + "): " + limpio);
        } catch (RuntimeException e) {
            throw new ArchivoCorruptoException("No se pudo crear la carta '" + limpio + "' (linea " + nLinea + ").");
        }
    }

    private List<String> leerLineas(Path path) throws PersistenciaException, ArchivoCorruptoException {
        try {
            if (Files.isDirectory(path)) {
                throw new PersistenciaException("La ruta indicada es una carpeta, no un archivo: " + path);
            }
            return Files.readAllLines(path, StandardCharsets.UTF_8);
        } catch (NoSuchFileException e) {
            throw new ArchivoNoEncontradoException("No se encontro el archivo: " + path);
        } catch (IOException e) {
            throw new PersistenciaException("No se pudo leer el archivo: " + path + ". " + e.getMessage(), e);
        }
    }

    private void escribirLineas(Path path, List<String> lineas) throws PersistenciaException {
        try {
            if (Files.exists(path) && Files.isDirectory(path)) {
                throw new PersistenciaException("La ruta indicada es una carpeta, no un archivo: " + path);
            }
            Path padre = path.getParent();
            if (padre != null) {
                Files.createDirectories(padre);
            }
            Files.write(path, lineas, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new PersistenciaException("No se pudo escribir el archivo: " + path + ". " + e.getMessage(), e);
        }
    }

    private Path rutaAPath(String ruta) throws PersistenciaException {
        if (ruta == null || ruta.isBlank()) {
            throw new PersistenciaException("La ruta del archivo no puede estar vacia.");
        }
        try {
            return Path.of(ruta.trim());
        } catch (RuntimeException e) {
            throw new PersistenciaException("La ruta del archivo no es valida: " + ruta, e);
        }
    }
}
