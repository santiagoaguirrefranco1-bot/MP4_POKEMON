package Modelo;

import java.util.ArrayList;
import java.util.List;

public abstract class CartaEntrenador extends ClaseCarta implements Activable {
    protected CartaEntrenador(String nombre) {
        super(nombre);
    }
    public boolean requiereObjetivo(){
        return false; 
    }
    public List<ClasePokemon> objetivosPosibles(Jugador jugador){ 
        return new ArrayList<>(); 
    }
    
}