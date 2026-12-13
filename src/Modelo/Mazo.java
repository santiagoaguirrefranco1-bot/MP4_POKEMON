package Modelo;

import Modelo.Excepciones.MazoInvalidoException;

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

    //20 cartas, maximo 2 copias por nombre y minimo 6 Pokemon basicos.
    public void validar() throws MazoInvalidoException {
        if (cartas.size() != 20) {
            throw new MazoInvalidoException(
                    "El mazo debe tener exactamente 20 cartas (tiene " + cartas.size() + ").");
        }

        //El mapa cuenta copias por nombre en O(1) por carta
        Map<String, Integer> copias = new HashMap<>();
        int pokemonBasicos = 0;
        for (ClaseCarta c : cartas) {
            copias.merge(c.getNombre(), 1, Integer::sum);
            if (c instanceof ClasePokemon p && p.esBasico()) pokemonBasicos++;
        }
        for (Map.Entry<String, Integer> entrada : copias.entrySet()) {
            if (entrada.getValue() > 2) {
                throw new MazoInvalidoException("No puede haber mas de 2 copias de '"
                        + entrada.getKey() + "' (hay " + entrada.getValue() + ").");
            }
        }
        if (pokemonBasicos < 6) {
            throw new MazoInvalidoException(
                    "El mazo necesita al menos 6 Pokemon basicos (tiene " + pokemonBasicos + ").");
        }
    }

    public boolean esValido() {
        try {
            validar();
            return true;
        } catch (MazoInvalidoException e) {
            return false;
        }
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
