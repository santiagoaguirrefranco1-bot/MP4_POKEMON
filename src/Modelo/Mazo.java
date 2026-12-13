package Modelo;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class Mazo {
    //El mazo es una pila/cola de robo: siempre se saca la carta de arriba
    //El arrayDeque permite robar en O(1); una List.remove(0) recorreria todo el mazo
    private final Deque<ClaseCarta> cartas;
    //El conjunto los tipos no se repiten y conservan el orden en que aparecen
    private final Set<ClaseTipo> tiposPokemon = new LinkedHashSet<>();

    public Mazo(List<ClaseCarta> cartas) {
        this.cartas = new ArrayDeque<>(cartas);
        calcularTipos();
    }

    //Se ejecuta solo una vez al crear el mazo cuando aun estan las 20 cartas
    private void calcularTipos() {
        for (ClaseCarta c : cartas) {
            if (c instanceof ClasePokemon p && p.getTipo() != ClaseTipo.INCOLORO) {
                tiposPokemon.add(p.getTipo());
            }
        }
        if (tiposPokemon.isEmpty()) {
            tiposPokemon.add(ClaseTipo.INCOLORO);
        }
    }

    //20 cartas, maximo 2 copias por nombre y minimo 6 Pokemon basicos (las evoluciones no cuentan como basicos)
    public boolean esValido() {
        if (cartas.size() != 20) return false;

        //El mapa cuenta copias por nombre en O(1) por carta
        Map<String, Integer> copias = new HashMap<>();
        int pokemon = 0;
        for (ClaseCarta c : cartas) {
            copias.merge(c.getNombre(), 1, Integer::sum);
            if (c instanceof ClasePokemon p && p.esBasico()) pokemon++;
        }
        for (int n : copias.values()) {
            if (n > 2) return false;
        }
        return pokemon >= 6;
    }

    public void barajar() {
        //Collections.shuffle trabaja sobre List, asi que se pasa temporalmente
        List<ClaseCarta> lista = new ArrayList<>(cartas);
        Collections.shuffle(lista);
        cartas.clear();
        cartas.addAll(lista);
    }

    //null si el mazo esta vacio
    public ClaseCarta robar() {
        return cartas.pollFirst();
    }

    public boolean estaVacio() {
        return cartas.isEmpty();
    }

    public int getCantidad() {
        return cartas.size();
    }

    public void agregarTodas(List<ClaseCarta> otras) {
        cartas.addAll(otras);
    }

    // Copia de las cartas en su orden actual 
    public List<ClaseCarta> getCartas() {
        return new ArrayList<>(cartas);
    }

    //Busca el primer Pokemon basico, lo saca del mazo y lo devuelve. null si no hay
    public ClasePokemon sacarPokemonBasico() {
        Iterator<ClaseCarta> it = cartas.iterator();
        while (it.hasNext()) {
            ClaseCarta c = it.next();
            if (c instanceof ClasePokemon p && p.esBasico()) {
                it.remove();
                return p;
            }
        }
        return null;
    }

    //Tipos de Pokemon sin Incoloro con los que se armo el mazo, de ahi sale la energia de la zona
    public List<ClaseTipo> getTiposPokemon() {
        return List.copyOf(tiposPokemon);
    }
}
