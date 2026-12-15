import Controlador.ControladorJuego;
import Modelo.FabricaCartas;
import Vista.VistaConsola;
import Vista.VistaGUI;
import Vista.VistaJuego;

import javax.swing.SwingUtilities;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

// Punto de arranque del programa.
// Aqui se elige el modo y se conectan las tres partes del MVC.
// Cambiar de modo solo significa crear otra vista: el Modelo y el Controlador no cambian.
public class App {
    public static void main(String[] args) {
        Scanner entrada = new Scanner(System.in, StandardCharsets.UTF_8);
        String modo = args.length > 0 ? args[0].trim().toLowerCase() : preguntarModo(entrada);
        String[] mazos = FabricaCartas.nombresMazos();

        switch (modo) {
            case "consola" -> {
                // La consola usa UTF-8 para que se vean bien los simbolos del juego.
                System.setOut(new PrintStream(System.out, true, StandardCharsets.UTF_8));
                VistaJuego vista = new VistaConsola(mazos, entrada);
                ControladorJuego controlador = new ControladorJuego(vista);
                controlador.configurarModoConsola(true);
                controlador.iniciar();
            }
            case "gui" -> SwingUtilities.invokeLater(() -> {
                VistaJuego vista = new VistaGUI(mazos);
                new ControladorJuego(vista).iniciar();
            });
            case "salir" -> System.out.println("Saliendo...");
            default -> System.out.println("Modo desconocido: '" + modo + "'. Usa 'consola' o 'gui'.");
        }
    }

    // Menu que se muestra cuando no se indica el modo por argumento.
    private static String preguntarModo(Scanner entrada) {
        System.out.println("=== POKEMON TCG POCKET ===");
        System.out.println("Elige el modo de juego:");
        System.out.println("  1) Consola");
        System.out.println("  2) GUI (ventana)");
        while (true) {
            System.out.print("Modo> ");
            if (!entrada.hasNextLine()) return "salir";
            String r = entrada.nextLine().trim().toLowerCase();
            if (r.equals("1") || r.equals("consola")) return "consola";
            if (r.equals("2") || r.equals("gui")) return "gui";
            System.out.println("[!] Escribe 1 o 2");
        }
    }
}
