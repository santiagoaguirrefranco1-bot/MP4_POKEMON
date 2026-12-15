package Vista;

import Modelo.CartaEntrenador;
import Modelo.ClaseCarta;
import Modelo.ClaseEvolucion;
import Modelo.ClasePokemon;
import Modelo.ClaseTipo;
import Modelo.Jugador;
import Modelo.Soporte;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.function.Consumer;

/**
 * La diferencia con la GUI es quien mueve el juego, en la GUI lo mueven los clics, aca hay un ciclo
 * de lectura que es "abrir" que hace lo mismo que los botones, lee lo que escribe el usuario y se lo avisa
 * al controlador con los mismos oyentes.
 */
public class VistaConsola implements VistaJuego {
    private static final String LINEA = "-".repeat(54);

    private enum Pantalla { INICIO, TRANSICION, TABLERO }

    // Menu del turno
    private static final Accion[] MENU = {
        Accion.ENERGIA, Accion.ENTRENADOR, Accion.BANCO, Accion.RETIRAR,
        Accion.ATACAR, Accion.PASAR, Accion.EVOLUCIONAR, Accion.GUARDAR
    };
    private static final String[] TEXTO_MENU = {
        "Adjuntar energia de zona", "Jugar carta de entrenador", "Colocar Pokemon en banco",
        "Retirar Pokemon activo", "Atacar", "Pasar turno", "Evolucionar Pokemon", "Guardar partida"
    };

    private final String[] nombresMazos;
    private final Scanner entrada;

    //a quien avisar cuando el usuario hace algo (los pone el controlador)
    private Runnable oyenteIniciar;
    private Runnable oyenteContinuar;
    private Consumer<Accion> oyenteAccion;


    private String nombre1 = "";
    private String nombre2 = "";
    private int mazo1;
    private int mazo2;


    private Pantalla pantalla = Pantalla.INICIO;
    private boolean terminado = false;
    private String nombreTransicion = "";

    //el ultimo estado que mando el controlador
    private Jugador actual;
    private Jugador rival;
    private int turno;
    private int premiosParaGanar;
    private final Map<Accion, Boolean> habilitadas = new EnumMap<>(Accion.class);
    private final Map<Accion, String> motivos = new EnumMap<>(Accion.class);

    //posicion en la mano de la carta que el jugador eligio para la accion en curso , -1 = ninguna
    private int seleccion = -1;

    public VistaConsola(String[] nombresMazos, Scanner entrada) {
        this.nombresMazos = nombresMazos;
        this.entrada = entrada;
    }

    //oyentes

    @Override
    public void setOyenteIniciar(Runnable oyente) {
        this.oyenteIniciar = oyente;
    }

    @Override
    public void setOyenteContinuar(Runnable oyente) {
        this.oyenteContinuar = oyente;
    }

    @Override
    public void setOyenteAccion(Consumer<Accion> oyente) {
        this.oyenteAccion = oyente;
    }

    //datos del formulario de inicio

    @Override
    public String getNombre1() {
        return nombre1;
    }

    @Override
    public String getNombre2() {
        return nombre2;
    }

    @Override
    public int getMazo1() {
        return mazo1;
    }

    @Override
    public int getMazo2() {
        return mazo2;
    }

    //bucle principal, es para leer lo que escribe el usuario segun la pantalla

    @Override
    public void abrir() {
        mostrarBienvenida();
        while (!terminado) {
            switch (pantalla) {
                case INICIO -> pedirDatosInicio();
                case TRANSICION -> esperarContinuar(); //pantallas
                case TABLERO -> turnoDelJugador();
            }
        }
    }

    public void mostrarBienvenida() {
        System.out.println(LINEA);
        System.out.println("   POKEMON TCG POCKET - Genetic Apex (version consola)");
        System.out.println(LINEA);
    }

    //formulario y el boton "Iniciar combate"
    private void pedirDatosInicio() {
        nombre1 = pedirNombre("Entrenador 1");
        mazo1 = elegirMazo(nombre1);
        nombre2 = pedirNombre("Entrenador 2");
        mazo2 = elegirMazo(nombre2);
        oyenteIniciar.run();
    }

    public String pedirNombre(String etiqueta) {
        System.out.print(etiqueta + ", ingresa tu nombre: ");
        String nombre = leerLinea().trim();
        return nombre.isEmpty() ? etiqueta : nombre;
    }

    //la posicion del mazo elegido empezando en 0 , y el controlador le suma 1
    public int elegirMazo(String nombreJugador) {
        System.out.println(nombreJugador + ", elige tu mazo:");
        for (int i = 0; i < nombresMazos.length; i++) {
            System.out.println((i + 1) + ". " + nombresMazos[i]);
        }
        return leerEntero(1, nombresMazos.length) - 1;
    }

    // lo mismo a la pantalla de transicion y el boton "Continuar"
    private void esperarContinuar() {
        limpiarPantalla(); // asi el otro jugador no ve lo que habia en pantalla
        System.out.println(LINEA);
        System.out.println("Turno de " + nombreTransicion);
        System.out.println(LINEA);
        System.out.print("Presiona ENTER para continuar: ");
        leerLinea();
        oyenteContinuar.run();
    }

    //tablero y los botones de accion que antes eran mostrarCampo y leerAccion
    private void turnoDelJugador() {
        imprimirTablero();
        Accion accion = MENU[leerEntero(1, MENU.length) - 1];

   
        //se muestra el mensaje con el motivo que no se puede hacer tal accion
        if (!habilitadas.getOrDefault(accion, true)) {
            mostrarMensaje(motivos.get(accion));
            return;
        }
        //en la GUI se selecciona la carta antes de pulsar, en consola se pregunta antes de avisar
        if (necesitaCarta(accion) && !elegirCartaDeLaMano(accion)) {
            return;
        }
        oyenteAccion.accept(accion);
        seleccion = -1;
    }

    private boolean necesitaCarta(Accion accion) {
        return accion == Accion.ENTRENADOR || accion == Accion.BANCO || accion == Accion.EVOLUCIONAR;
    }

    //muestra solo las cartas de la mano que sirven para la accion 
    //y guarda la posicion de la elegida dentro de la mano completa
    private boolean elegirCartaDeLaMano(Accion accion) {
        List<ClaseCarta> candidatas = new ArrayList<>();
        List<String> nombres = new ArrayList<>();
        for (ClaseCarta c : actual.getMano()) {
            if (sirvePara(accion, c)) {
                candidatas.add(c);
                nombres.add(c.getNombre() + (c instanceof Soporte ? " (Soporte)"
                        : c instanceof CartaEntrenador ? " (Objeto)" : ""));
            }
        }
        if (candidatas.isEmpty()) {
            mostrarMensaje(switch (accion) {
                case ENTRENADOR -> "No tienes cartas de entrenador en la mano";
                case BANCO -> "No tienes Pokemon en la mano";
                default -> "No tienes cartas de evolucion en la mano";
            });
            return false;
        }
        String titulo = switch (accion) {
            case ENTRENADOR -> "Que carta de entrenador juegas?";
            case BANCO -> "Que Pokemon colocas en el banco?";
            default -> "Que carta de evolucion juegas?";
        };
        int i = pedirOpcion(titulo, nombres, true);
        if (i < 0) return false;

        //la posicion en la lista filtrada no es la de la mano, se busca la carta elegida en la mano
        ClaseCarta elegida = candidatas.get(i);
        for (int k = 0; k < actual.getMano().size(); k++) {
            if (actual.getMano().get(k) == elegida) seleccion = k;
        }
        return true;
    }

    private boolean sirvePara(Accion accion, ClaseCarta c) {
        return switch (accion) {
            case ENTRENADOR -> c instanceof CartaEntrenador;
            case BANCO -> c instanceof ClasePokemon p && p.esBasico();
            default -> c instanceof ClaseEvolucion;
        };
    }

    @Override
    public int getIndiceCartaSeleccionada() {
        return seleccion;
    }

    //cambio de pantalla

    @Override
    public void mostrarInicio() {
        pantalla = Pantalla.INICIO;
    }

    @Override
    public void mostrarTransicion(String nombreJugador) {
        nombreTransicion = nombreJugador;
        pantalla = Pantalla.TRANSICION;
    }

    @Override
    public void mostrarTablero() {
        pantalla = Pantalla.TABLERO;
    }

    @Override
    public void cerrar() {
        terminado = true;
    }

    //mensajes

    public void mostrarMensaje(String mensaje) {
        System.out.println(">> " + mensaje);
    }

    @Override
    public void mostrarError(String mensaje) {
        mostrarMensaje(mensaje);
    }

    @Override
    public void mostrarInfo(String titulo, String mensaje) {
        limpiarPantalla();
        mostrarMensaje(mensaje);
        System.out.print("Presiona ENTER cuando estes listo: ");
        leerLinea();
    }

    //devuelve el indice elegido empezando en 0 o -1 si cancela, si no se permite cancelar, vuelve e insiste
    @Override
    public int pedirOpcion(String titulo, List<String> opciones, boolean permitirCancelar) {
        System.out.println(titulo);
        for (int i = 0; i < opciones.size(); i++) {
            System.out.println((i + 1) + ". " + opciones.get(i));
        }
        if (permitirCancelar) System.out.println("0. Cancelar");
        int n = leerEntero(permitirCancelar ? 0 : 1, opciones.size());
        return n - 1;
    }

    @Override
    public void anunciarGanador(Jugador ganador, String motivo) {
        System.out.println();
        System.out.println(LINEA);
        System.out.println("¡" + ganador.getNombre() + " es el nuevo Ganador!");
        System.out.println("Gano porque " + motivo);
        System.out.println(LINEA);
    }

    @Override
    public boolean preguntarOtraPartida() {
        while (true) {
            System.out.print("Desean jugar otra partida? (s/n): ");
            String r = leerLinea();
            if (r.equalsIgnoreCase("s")) return true;
            if (r.equalsIgnoreCase("n")) return false;
            System.out.println("Opcion invalida, Escribe s o n");
        }
    }

    //registro de eventos

    @Override
    public void limpiarLog() {
        //nada que limpiar lo anterior ya paso por pantalla
    }

    @Override
    public void agregarLog(String mensaje) {
        mostrarMensaje(mensaje);
    }

    @Override
    public String pedirTexto(String mensaje) {
        System.out.print(mensaje + ": ");
        return leerLinea().trim();
    }

    //el estado que manda el controlador

    @Override
    public void configurarAccion(Accion accion, boolean habilitada, String motivo) {
        habilitadas.put(accion, habilitada);
        motivos.put(accion, motivo);
    }

    //guarda lo que manda el controlador, se imprime en turnoDelJugador().
    @Override
    public void pintarTablero(Jugador actual, Jugador rival, int turno, int premiosParaGanar) {
        this.actual = actual;
        this.rival = rival;
        this.turno = turno;
        this.premiosParaGanar = premiosParaGanar;
    }

    //el "dibujo" por consola del tablero

    private void imprimirTablero() {
        System.out.println();
        System.out.println(LINEA);
        System.out.println("TURNO " + turno + " - " + actual.getNombre());
        System.out.println(LINEA);

        System.out.println("RIVAL (" + rival.getNombre() + ")" + barraDe(rival.getActivo()));
        imprimirCampo(rival);
        System.out.println("Puntos de premio rival: " + rival.getPuntosPremio() + "/" + premiosParaGanar);
        System.out.println();

        System.out.println("TU CAMPO (" + actual.getNombre() + ")" + barraDe(actual.getActivo()));
        imprimirCampo(actual);
        System.out.println("Puntos de premio propios: " + actual.getPuntosPremio() + "/" + premiosParaGanar);
        System.out.println();

        ClaseTipo zona = actual.getZonaEnergia();
        System.out.println("Zona de energia: " + (zona == null ? "-" : zona.getSimbolo()
                + (actual.isEnergiaDisponible() ? " (disponible)" : " (ya usada)")));
        System.out.println("Tu mano (" + actual.getMano().size() + " cartas):");
        int n = 1;
        for (ClaseCarta c : actual.getMano()) {
            System.out.println("  " + n++ + ". " + c.getNombre());
        }
        System.out.println(LINEA);
        System.out.println("Que deseas hacer?");
        for (int i = 0; i < TEXTO_MENU.length; i++) {
            System.out.println((i + 1) + ". " + TEXTO_MENU[i]);
        }
        System.out.println(LINEA);
    }

    private void imprimirCampo(Jugador j) {
        ClasePokemon activo = j.getActivo();
        System.out.println("[Activo] " + (activo == null ? "-" : activo.getNombre()
                + "   Energia adjunta: " + energias(activo)));
        StringBuilder banco = new StringBuilder("[Banco] ");
        if (j.getBanco().isEmpty()) banco.append("-");
        for (ClasePokemon p : j.getBanco()) {
            banco.append(p.getNombre()).append(" (").append(p.getPsActual()).append(" PS)  ");
        }
        System.out.println(banco);
    }

    private String barraDe(ClasePokemon p) {
        if (p == null) return "";
        int llenos = (int) Math.round(10.0 * p.getPsActual() / p.getPsMax());
        if (p.getPsActual() > 0 && llenos == 0) llenos = 1;
        return "   PS: " + "#".repeat(llenos) + "-".repeat(10 - llenos)
                + " " + p.getPsActual() + "/" + p.getPsMax();
    }

    private String energias(ClasePokemon p) {
        if (p.getEnergias().isEmpty()) return "ninguna";
        StringBuilder sb = new StringBuilder();
        for (ClaseTipo e : p.getEnergias()) sb.append(e.getSimbolo());
        return sb.toString();
    }

    //las lineas en blanco hacen que la mano del jugador anterior salga de la pantalla
    private void limpiarPantalla() {
        System.out.println("\n".repeat(40));
    }

    //lectura de datos

    private String leerLinea() {
        if (!entrada.hasNextLine()) {
            System.out.println();
            System.out.println("Entrada cerrada, Saliendo");
            System.exit(0);
        }
        return entrada.nextLine();
    }

    private int leerEntero(int min, int max) {
        while (true) {
            System.out.print("> ");
            String linea = leerLinea().trim();
            try {
                int n = Integer.parseInt(linea);
                if (n >= min && n <= max) return n;
            } catch (NumberFormatException e) {
                System.out.println("Eso no es un numero: '" + linea + "'.");
                continue;
            }
            System.out.println("Opcion invalida, Ingresa un numero entre " + min + " y " + max);
        }
    }
}