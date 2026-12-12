package Modelo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import Modelo.Excepciones.MazoInvalidoException;

public class Mazo {
    private final List<ClaseCarta> cartas;
    private final List<ClaseTipo> tiposPokemon = new ArrayList<>();

    public Mazo(List<ClaseCarta> cartas) {
        this.cartas = new ArrayList<>(cartas);
        calcularTipos();
    }

    //Se ejecuta solo una vez al crear el mazo cuando aun estan las 20 cartas
    private void calcularTipos() {
        for (ClaseCarta c : cartas) {
            if (c instanceof ClasePokemon p && p.getTipo() != ClaseTipo.INCOLORO && !tiposPokemon.contains(p.getTipo())) {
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
        Collections.shuffle(cartas);
    }

    //null si el mazo esta vacio
    public ClaseCarta robar() {
        if (cartas.isEmpty()) return null;
        return cartas.remove(0);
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

    //Busca el primer Pokemon basico lo saca del mazo y lo devuelve, null si no hay
    public ClasePokemon sacarPokemonBasico() {
        for (int i = 0; i < cartas.size(); i++) {
            if (cartas.get(i) instanceof ClasePokemon p && p.esBasico()) {
                cartas.remove(i);
                return p;
            }
        }
        return null;
    }

    //Tipos de Pokemon sin Incoloro con los que se armo el mazo, de ahi sale la energia de la zona
    public List<ClaseTipo> getTiposPokemon() {
        return Collections.unmodifiableList(tiposPokemon);
    }
}