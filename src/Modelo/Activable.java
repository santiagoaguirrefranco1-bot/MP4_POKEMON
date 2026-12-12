package Modelo;

import java.util.List;

public interface Activable {
    // Si la carta necesita que el jugador elija un Pokemon, el CONTROLADOR pregunta y se lo pasa.
    default boolean requiereObjetivo() {
        return false;
    }

    // Pokemon sobre los que la carta puede actuar (solo importa si requiereObjetivo() es true).
    default List<ClasePokemon> getObjetivos(Jugador jugador) {
        return List.of();
    }

    // objetivo es null cuando la carta no necesita elegir un Pokemon.
    boolean activar(Jugador jugador, Partida partida, ClasePokemon objetivo);
}