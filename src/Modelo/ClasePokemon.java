package Modelo;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;

public class ClasePokemon extends ClaseCarta {
    private final ClaseTipo tipo;
    private final int psMax;
    private int psActual;
    private final int costoRetirada;
    private final List<ClaseAtaque> ataques;
    private final List<ClaseTipo> energias = new ArrayList<>();
    //Atributos del mini proyecto 2
    //Pila de evoluciones la carta inmediatamente anterior queda en el tope
    private final Deque<ClasePokemon> cadenaPrevia = new ArrayDeque<>();
    private boolean listoParaEvolucionar;    // falso hasta que empiece el próximo turno de su dueño

    public ClasePokemon(String nombre, ClaseTipo tipo, int ps,
                        int costoRetirada, List<ClaseAtaque> ataques) {
        super(nombre);
        this.tipo = tipo;
        this.psMax = ps;
        this.psActual = ps;
        this.costoRetirada = costoRetirada;
        this.ataques = new ArrayList<>(ataques);
    }
    
    public void recibirDanio(int danio){
    psActual = psActual - danio;
    if(psActual < 0) {
        psActual = 0;
        }
    }
    
    public void curar(int ps){
    psActual = psActual + ps;
    if (psActual > psMax) {
        psActual = psMax;
        }
    }

    public boolean estaDerrotado() {
        return psActual == 0;
    }

    public void adjuntarEnergia(ClaseTipo energia) {
        energias.add(energia);
    }

    public void descartarEnergias(int cantidad){
        for (int i = 0; i < cantidad && !energias.isEmpty(); i++){
            energias.remove(energias.size() - 1);
        }
    }

    // El costo incoloro se paga con cualquier energia los demas con su mismo tipo
    public boolean puedeAtacar(ClaseAtaque ataque) {
        if (ataque.getTipoCosto() == ClaseTipo.INCOLORO) {
            return energias.size() >= ataque.getCosto();
        }
        int coinciden = 0;
        for (ClaseTipo e : energias) {
            if (e == ataque.getTipoCosto()) coinciden++;
        }
        return coinciden >= ataque.getCosto();
    }

    // Los Pokemon-ex sobrescriben este metodo para dar 2.
    public int getPuntosPremio() {
        return 1;
    }

    public ClaseTipo getTipo(){
        return tipo;
    }
    public int getPsMax(){
        return psMax; 
    }
    public int getPsActual(){ 
        return psActual;
    }
    public int getCostoRetirada(){
        return costoRetirada; 
    }
    public List<ClaseAtaque> getAtaques(){
        return Collections.unmodifiableList(ataques);
    }
    public List<ClaseTipo> getEnergias(){
        return Collections.unmodifiableList(energias); 
    }

    public String resumen() {
        StringBuilder sb = new StringBuilder();
        sb.append(getNombre())
          .append(" [").append(getTipo().getSimbolo()).append("] ")
          .append(getPsActual()).append("/").append(getPsMax()).append(" PS");
        if (!energias.isEmpty()) {
            sb.append(" | Energia: ");
            for (ClaseTipo e : energias) sb.append(e.getSimbolo());
        }
        if (!ataques.isEmpty()) {
            sb.append(" | Atq: ");
            for (int i = 0; i < ataques.size(); i++) {
                if (i > 0) sb.append(", ");
                ClaseAtaque a = ataques.get(i);
                sb.append(a.getNombre()).append("(").append(a.getDanioBase()).append(")");
            }
        }
        return sb.toString();
    }

    //Metodos del mini proyecto 2

    public boolean esBasico(){ 
        return true; 
    }
    public String getEtapa(){ 
        return "Basico"; 
    }

    public void heredarEstado(ClasePokemon previa) {            // Copia el daño y las energias
        int danio = previa.getPsMax() - previa.getPsActual();   //de la carta anterior a esta carta
        psActual = psMax - danio;
        energias.addAll(previa.getEnergias());
        //Se copia la pila anterior y se apila la carta que evoluciona
        cadenaPrevia.clear();
        cadenaPrevia.addAll(previa.getCadenaPrevia());
        cadenaPrevia.push(previa);
    }

    // La carta inmediatamente anterior tope de la pila o null si es basico
    public ClasePokemon getAnterior(){
        return cadenaPrevia.peekFirst();
        }

    //Todas las cartas anteriores, de la mas reciente a la mas antigua
    public List<ClasePokemon> getCadenaPrevia() {
        return List.copyOf(cadenaPrevia);
    }

    public boolean isListoParaEvolucionar(){ 
        return listoParaEvolucionar; 
    }
    public void habilitarEvolucion(){ 
        listoParaEvolucionar = true; 
    }

    // Restaura el estado de un Pokemon en juego
    public void restaurarEstado(int psActual, List<ClaseTipo> energias,boolean listoParaEvolucionar, ClasePokemon anterior) {
        if (psActual < 0) psActual = 0;
        if (psActual > psMax) psActual = psMax;
        this.psActual = psActual;
        this.energias.clear();
        if (energias != null) {
            this.energias.addAll(energias);
        }
        this.listoParaEvolucionar = listoParaEvolucionar;
        //Se reconstruye la pila a partir de la evolucion inmediatamente anterior
        cadenaPrevia.clear();
        if (anterior != null) {
            cadenaPrevia.addAll(anterior.getCadenaPrevia());
            cadenaPrevia.push(anterior);
        }
    }

}
