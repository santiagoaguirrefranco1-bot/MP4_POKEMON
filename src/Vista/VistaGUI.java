package Vista;

import Modelo.ClaseCarta;
import Modelo.ClasePokemon;
import Modelo.ClaseTipo;
import Modelo.Jugador;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Image;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 *solo dibuja y captura clics, no conoce a Partida ni decide nada del juego
 *lo que el usuario hace se lo avisa al controlador con los "oyentes" (setOyente)
 *lo que hay que mostrar se lo manda el controlador con metodos publicos (como pintarTablero, agregarLog)
 */
public class VistaGUI extends JFrame implements VistaJuego {

    private static final int MAX_BANCO = 2;
    private static final int CASILLAS_POR_CAMPO = 1 + MAX_BANCO;

    private final CardLayout pantallas = new CardLayout();
    private final JPanel contenedor = new JPanel(pantallas);

    //pantalla de inicio
    private final JTextField campoNombre1 = crearCampoTranslucido();
    private final JTextField campoNombre2 = crearCampoTranslucido();
    private final JComboBox<String> comboMazo1;
    private final JComboBox<String> comboMazo2;

    //pantalla de transicion
    private final JLabel lblTransicion = new JLabel("", SwingConstants.CENTER);
    private final JButton btnContinuar = new JButton("Continuar");

    //tablero: casillas 0-2 = rival (activo, banco 1, banco 2), 3-5 = jugador actual
    private final JLabel[] lblNombre = new JLabel[2 * CASILLAS_POR_CAMPO];
    private final JLabel[] lblEtapa = new JLabel[2 * CASILLAS_POR_CAMPO];
    private final JProgressBar[] barraPs = new JProgressBar[2 * CASILLAS_POR_CAMPO];
    private final JLabel[] lblEnergias = new JLabel[2 * CASILLAS_POR_CAMPO];

    private final JLabel lblTurno = new JLabel("", SwingConstants.CENTER);
    private final JPanel panelRival = new JPanel(new BorderLayout(4, 4));
    private final JPanel panelPropio = new JPanel(new BorderLayout(4, 4));
    private final JLabel lblDatosRival = new JLabel(" ");
    private final JLabel lblDatosPropio = new JLabel(" ");
    private final JLabel lblZonaEnergia = new JLabel(" ");

    private final JPanel panelMano = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 6));
    private final List<JToggleButton> botonesMano = new ArrayList<>();
    private ButtonGroup grupoMano = new ButtonGroup();

    private final JTextArea log = new JTextArea();
    private String textoFin = "";                 // el mensaje del ganador (esto lo hace anunciarGanador)

    //un boton por cada Accion
    private final Map<Accion, JButton> botonesAccion = new EnumMap<>(Accion.class);

    //a quien avisar cuando el usuario hace algo (los pone el controlador)
    private Runnable oyenteIniciar;
    private Runnable oyenteContinuar;
    private Consumer<Accion> oyenteAccion;

    public VistaGUI(String[] nombresMazos) {
        comboMazo1 = new JComboBox<>(nombresMazos);
        comboMazo2 = new JComboBox<>(nombresMazos);

        setTitle("Pokemon TCG Pocket");
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        contenedor.add(crearPantallaInicio(), "inicio");
        contenedor.add(crearPantallaTransicion(), "transicion");
        contenedor.add(crearPantallaTablero(), "tablero");
        add(contenedor);

        setSize(1000, 700);
        setLocationRelativeTo(null);
    }

    //los oyentes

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

    //formulario de inicio

    @Override
    public String getNombre1() {
        return campoNombre1.getText().trim();
    }

    @Override
    public String getNombre2() {
        return campoNombre2.getText().trim();
    }

    //posicion elegida en el combo 
    @Override
    public int getMazo1() {
        return comboMazo1.getSelectedIndex();
    }

    @Override
    public int getMazo2() {
        return comboMazo2.getSelectedIndex();
    }

    //el cambio de pantalla

    @Override
    public void abrir() {
        setVisible(true);
    }

    @Override
    public void mostrarInicio() {
        pantallas.show(contenedor, "inicio");
    }

    @Override
    public void mostrarTransicion(String nombreJugador) {
        lblTransicion.setText("Turno de " + nombreJugador + " - presiona Continuar");
        pantallas.show(contenedor, "transicion");
    }

    @Override
    public void mostrarTablero() {
        pantallas.show(contenedor, "tablero");
    }

    //mensajes

    @Override
    public void mostrarError(String mensaje) {
        JOptionPane.showMessageDialog(this, mensaje, "Aviso", JOptionPane.ERROR_MESSAGE);
    }

    @Override
    public void mostrarInfo(String titulo, String mensaje) {
        JOptionPane.showMessageDialog(this, mensaje, titulo, JOptionPane.INFORMATION_MESSAGE);
    }

    //este devuelve el indice elegido o -1 si cancela, si no se permite cancelar vuelve a preguntar
    @Override
    public int pedirOpcion(String titulo, List<String> opciones, boolean permitirCancelar) {
        // Se muestra como lista para evitar ventanas muy anchas cuando hay muchas opciones/rutas.
        List<String> opcionesMostradas = new ArrayList<>();
        for (String opcion : opciones) {
            opcionesMostradas.add(resumirOpcion(opcion));
        }
        if (permitirCancelar) {
            opcionesMostradas.add("Cancelar");
        }

        String mensaje = titulo;
        if (opciones.size() > 4) {
            StringBuilder detalle = new StringBuilder(titulo).append("\n\nOpciones:");
            for (int i = 0; i < opciones.size(); i++) {
                detalle.append("\n").append(i + 1).append(". ").append(resumirOpcion(opciones.get(i)));
            }
            mensaje = detalle.toString();
        }

        Object seleccionInicial = opcionesMostradas.isEmpty() ? null : opcionesMostradas.get(0);
        while (true) {
            Object elegido = JOptionPane.showInputDialog(
                    this,
                    mensaje,
                    "Elige una opcion",
                    JOptionPane.QUESTION_MESSAGE,
                    null,
                    opcionesMostradas.toArray(),
                    seleccionInicial
            );
            if (elegido == null) {
                if (permitirCancelar) return -1;
                continue;
            }
            int indice = opcionesMostradas.indexOf(elegido.toString());
            if (indice >= 0 && indice < opciones.size()) return indice;
            if (permitirCancelar && indice == opciones.size()) return -1;
        }
    }

    private String resumirOpcion(String opcion) {
        if (opcion == null) return "";
        String texto = opcion.trim();
        int max = 55;
        if (texto.length() <= max) return texto;
        return texto.substring(0, max - 3) + "...";
    }

    //la GUI guarda el mensaje y lo muestra junto con la pregunta de "jugar otra partida"
    @Override
    public void anunciarGanador(Jugador ganador, String motivo) {
        textoFin = ganador.getNombre() + " es el nuevo Maestro Pokemon!\nGano porque " + motivo;
    }

    //true = jugar otra partida, false = salir
    @Override
    public boolean preguntarOtraPartida() {
        Object[] opciones = { "Jugar otra partida", "Salir" };
        int r = JOptionPane.showOptionDialog(this, textoFin, "Fin del duelo",
                JOptionPane.DEFAULT_OPTION, JOptionPane.INFORMATION_MESSAGE, null, opciones, opciones[0]);
        return r == 0;
    }

    @Override
    public void cerrar() {
        dispose();
        System.exit(0);
    }

    //el registro de eventos

    @Override
    public void limpiarLog() {
        log.setText("");
    }

    @Override
    public void agregarLog(String mensaje) {
        log.append(mensaje + "\n");
        log.setCaretPosition(log.getDocument().getLength()); // baja el scroll al final
    }

    @Override
    public String pedirTexto(String mensaje) {
        String r = JOptionPane.showInputDialog(this, mensaje, "Entrada", JOptionPane.QUESTION_MESSAGE);
        return r == null ? null : r.trim();
    }

    //  ---- botones de accion ----

    //habilita o deshabilita una accion. Si no se puede, el motivo queda como tooltip
    @Override
    public void configurarAccion(Accion accion, boolean habilitada, String motivo) {
        JButton boton = botonesAccion.get(accion);
        boton.setEnabled(habilitada);
        boton.setToolTipText(habilitada ? null : motivo);
    }

    //posicion de la carta seleccionada en la mano, o -1 si no hay ninguna
    @Override
    public int getIndiceCartaSeleccionada() {
        for (int i = 0; i < botonesMano.size(); i++) {
            if (botonesMano.get(i).isSelected()) return i;
        }
        return -1;
    }

    //pantalla de inicio

    private JPanel crearPantallaInicio() {
        JPanel panel = panelConFondo("img/Inicio.jpg");
        panel.setLayout(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JLabel titulo = new JLabel("POKEMON TCG POCKET", SwingConstants.CENTER);
        titulo.setFont(new Font("Arial", Font.BOLD, 22));
        titulo.setForeground(Color.WHITE);
        panel.add(titulo, BorderLayout.NORTH);

        //combos con el mismo estilo translucido de los campos de texto
        Color fondoCampo = new Color(255, 255, 255, 90);
        comboMazo1.setBackground(fondoCampo);
        comboMazo2.setBackground(fondoCampo);

        JPanel formulario = new JPanel(new GridLayout(4, 2, 10, 10));
        formulario.setOpaque(false); // dejar ver el fondo de inicio
        JLabel lblE1 = new JLabel("Entrenador 1:");
        lblE1.setForeground(Color.WHITE);
        JLabel lblM1 = new JLabel("Mazo del entrenador 1:");
        lblM1.setForeground(Color.WHITE);
        JLabel lblE2 = new JLabel("Entrenador 2:");
        lblE2.setForeground(Color.WHITE);
        JLabel lblM2 = new JLabel("Mazo del entrenador 2:");
        lblM2.setForeground(Color.WHITE);
        formulario.add(lblE1);
        formulario.add(campoNombre1);
        formulario.add(lblM1);
        formulario.add(comboMazo1);
        formulario.add(lblE2);
        formulario.add(campoNombre2);
        formulario.add(lblM2);
        formulario.add(comboMazo2);
        panel.add(formulario, BorderLayout.CENTER);

        JButton botonIniciar = new JButton("INICIAR COMBATE");
        botonIniciar.addActionListener(e -> {
            if (oyenteIniciar != null) oyenteIniciar.run();
        });
        panel.add(botonIniciar, BorderLayout.SOUTH);

        return panel;
    }

    //pantalla de transicion entre turnos

    private JPanel crearPantallaTransicion() {
        JPanel panel = panelConFondo("img/Transicion.jpg");
        panel.setLayout(new GridBagLayout());
        lblTransicion.setFont(new Font("Arial", Font.BOLD, 28));
        lblTransicion.setForeground(Color.WHITE);
        btnContinuar.setFont(new Font("Arial", Font.BOLD, 18));
        btnContinuar.addActionListener(e -> {
            if (oyenteContinuar != null) oyenteContinuar.run();
        });

        JPanel caja = new JPanel(new GridLayout(2, 1, 10, 25));
        caja.setOpaque(false);
        caja.add(lblTransicion);
        caja.add(btnContinuar);
        panel.add(caja);
        return panel;
    }

    //pantalla del tablero (construccion)

    private JPanel crearPantallaTablero() {
        JPanel panel = panelConFondo("img/Tablero.jpg");
        panel.setLayout(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        lblTurno.setFont(new Font("Arial", Font.BOLD, 20));
        lblTurno.setForeground(Color.WHITE);
        lblTurno.setOpaque(true);
        lblTurno.setBackground(new Color(0, 0, 0, 120));
        panel.add(lblTurno, BorderLayout.NORTH);

        //centro: arriba el rival (casillas 0-2), abajo yo (casillas 3-5)
        JPanel centro = new JPanel(new GridLayout(2, 1, 8, 8));
        centro.setOpaque(false);
        armarCampo(panelRival, lblDatosRival, 0);
        armarCampo(panelPropio, lblDatosPropio, CASILLAS_POR_CAMPO);
        centro.add(panelRival);
        centro.add(panelPropio);
        panel.add(centro, BorderLayout.CENTER);

        //derecha: registro de eventos
        log.setEditable(false);
        log.setLineWrap(true);
        log.setWrapStyleWord(true);
        JScrollPane scrollLog = new JScrollPane(log);
        scrollLog.setBorder(BorderFactory.createTitledBorder("Registro de eventos"));
        scrollLog.setPreferredSize(new Dimension(260, 0));
        panel.add(scrollLog, BorderLayout.EAST);

        //abajo: zona de energia, mano y botones de accion
        JPanel sur = new JPanel(new BorderLayout(4, 4));
        sur.setOpaque(false);
        lblZonaEnergia.setForeground(Color.WHITE);
        lblZonaEnergia.setOpaque(true);
        lblZonaEnergia.setBackground(new Color(0, 0, 0, 120));
        sur.add(lblZonaEnergia, BorderLayout.NORTH);
        panelMano.setOpaque(false);
        sur.add(panelMano, BorderLayout.CENTER);

        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 6));
        acciones.setOpaque(false);
        for (Accion accion : Accion.values()) {
            JButton boton = new JButton(accion.getTexto());
            //el boton solo avisa que accion se pidio, el controlador decide que hacer
            boton.addActionListener(e -> {
                if (oyenteAccion != null) oyenteAccion.accept(accion);
            });
            botonesAccion.put(accion, boton);
            acciones.add(boton);
        }
        sur.add(acciones, BorderLayout.SOUTH);
        panel.add(sur, BorderLayout.SOUTH);

        return panel;
    }

    //un campo = fila con 3 casillas (activo, banco 1, banco 2) + una linea de datos abajo
    //"primera" es el indice de la primera casilla de ese campo: 0 rival, 3 propio.
    private void armarCampo(JPanel campo, JLabel lblDatos, int primera) {
        campo.setOpaque(false);
        campo.setBackground(new Color(255, 255, 255, 160)); 
        lblDatos.setOpaque(true);
        lblDatos.setBackground(new Color(255, 255, 255, 90)); // translucido para no tapar el fondo

        JPanel fila = new JPanel(new GridLayout(1, CASILLAS_POR_CAMPO, 8, 8));
        fila.setOpaque(false);
        fila.add(crearCasilla(primera, "Activo"));
        for (int b = 1; b <= MAX_BANCO; b++) {
            fila.add(crearCasilla(primera + b, "Banco " + b));
        }
        campo.add(fila, BorderLayout.CENTER);
        campo.add(lblDatos, BorderLayout.SOUTH);
    }

    //crea los componentes de una casilla y los guarda en los arreglos en la posicion i
    private JPanel crearCasilla(int i, String titulo) {
        lblNombre[i] = new JLabel();
        lblNombre[i].setFont(lblNombre[i].getFont().deriveFont(Font.BOLD, 14f));
        lblEtapa[i] = new JLabel();
        barraPs[i] = new JProgressBar();
        barraPs[i].setStringPainted(true);
        lblEnergias[i] = new JLabel();

        JPanel casilla = new JPanel();
        casilla.setLayout(new BoxLayout(casilla, BoxLayout.Y_AXIS));
        casilla.setBorder(BorderFactory.createTitledBorder(titulo));
        casilla.setOpaque(true);
        casilla.setBackground(new Color(255, 255, 255, 90)); // translucido, deja ver el fondo del tablero

        for (JComponent c : new JComponent[] { lblNombre[i], lblEtapa[i], barraPs[i], lblEnergias[i] }) {
            c.setAlignmentX(Component.LEFT_ALIGNMENT);
            casilla.add(c);
        }
        pintarPokemon(i, null);
        return casilla;
    }

    //hacer el tablero con los datos que manda el controlador

    @Override
    public void pintarTablero(Jugador actual, Jugador rival, int turno, int premiosParaGanar) {
        lblTurno.setText("TURNO " + turno + " - " + actual.getNombre());
        pintarCampo(panelRival, lblDatosRival, 0, "RIVAL (" + rival.getNombre() + ")", rival, premiosParaGanar);
        pintarCampo(panelPropio, lblDatosPropio, CASILLAS_POR_CAMPO, "TU CAMPO (" + actual.getNombre() + ")",
                actual, premiosParaGanar);

        if (actual.getZonaEnergia() == null) {
            lblZonaEnergia.setText("Zona de energia: -");
        } else {
            lblZonaEnergia.setText("Zona de energia: " + actual.getZonaEnergia().getSimbolo()
                    + (actual.isEnergiaDisponible() ? " (disponible)" : " (ya usada)"));
        }
        pintarMano(actual);
    }

    private void pintarCampo(JPanel panel, JLabel lblDatos, int primera, String titulo, Jugador j,
                             int premiosParaGanar) {
        panel.setBorder(BorderFactory.createTitledBorder(titulo));
        pintarPokemon(primera, j.getActivo());
        for (int b = 0; b < MAX_BANCO; b++) {
            //si hay un pokemon en esa posicion del banco lo muestra, si no null = vacio
            pintarPokemon(primera + 1 + b, b < j.getBanco().size() ? j.getBanco().get(b) : null);
        }
        lblDatos.setText("Puntos de premio: " + j.getPuntosPremio() + "/" + premiosParaGanar
                + "     Cartas en el mazo: " + j.getMazo().getCantidad());
    }

    //dibuja la casilla i con los datos del pokemon p, p == null es "casilla vacia"
    private void pintarPokemon(int i, ClasePokemon p) {
        if (p == null) {
            lblNombre[i].setText("(vacio)");
            lblEtapa[i].setText(" ");
            barraPs[i].setMaximum(1);
            barraPs[i].setValue(0);
            barraPs[i].setString("-");
            barraPs[i].setForeground(Color.GRAY);
            lblEnergias[i].setText(" ");
            return;
        }
        lblNombre[i].setText(p.getNombre());
        lblEtapa[i].setText(p.getEtapa() + " - " + p.getTipo());
        barraPs[i].setMaximum(p.getPsMax());
        barraPs[i].setValue(p.getPsActual());
        barraPs[i].setString(p.getPsActual() + "/" + p.getPsMax());
        barraPs[i].setForeground(colorSegunVida(p));

        StringBuilder energias = new StringBuilder();
        for (ClaseTipo e : p.getEnergias()) {
            energias.append(e.getSimbolo());
        }
        lblEnergias[i].setText("Energia: " + (energias.length() == 0 ? "ninguna" : energias));
    }

    //esto es para la vida, verde si le queda mas de la mitad de vida, naranja hasta un cuarto, rojo si menos
    private Color colorSegunVida(ClasePokemon p) {
        double porcentaje = (double) p.getPsActual() / p.getPsMax();
        if (porcentaje > 0.5) return new Color(76, 175, 80);
        if (porcentaje > 0.25) return new Color(255, 152, 0);
        return new Color(211, 47, 47);
    }

    //el JToggleButton es para dejar la carta hundida al seleccionarla
    //el ButtonGroup hace que solo una carta este seleccionada a la vez
    private void pintarMano(Jugador actual) {
        panelMano.removeAll();
        botonesMano.clear();
        grupoMano = new ButtonGroup();

        for (ClaseCarta c : actual.getMano()) {
            JToggleButton boton = new JToggleButton(c.getNombre());
            grupoMano.add(boton);
            botonesMano.add(boton);
            panelMano.add(boton);
        }
        panelMano.setBorder(BorderFactory.createTitledBorder(
                "Tu mano (" + actual.getMano().size() + " cartas) - selecciona una carta y luego una accion"));
        panelMano.revalidate();
        panelMano.repaint();
    }

    //crea un panel que dibuja una imagen escalada al tamaño del panel
    //la ruta es relativa al directorio de trabajo (raiz del proyecto), como por ejemplo: "img/Inicio.jpg"
    private JPanel panelConFondo(String ruta) {
        Image fondo = new ImageIcon(ruta).getImage();
        return new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                g.drawImage(fondo, 0, 0, getWidth(), getHeight(), this);
            }
        };
    }

    //campo de texto translúcido para que se vea el fondo detras
    private JTextField crearCampoTranslucido() {
        JTextField campo = new JTextField();
        campo.setOpaque(false);
        campo.setBackground(new Color(255, 255, 255, 90));
        campo.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(255, 255, 255, 160)),
                BorderFactory.createEmptyBorder(4, 6, 4, 6)));
        return campo;
    }
}