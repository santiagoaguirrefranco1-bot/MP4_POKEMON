package Modelo;

import java.util.ArrayList;
import java.util.List;

public class Misty extends Soporte {
    public Misty() {
        super("Misty");
    }

    @Override
    public boolean requiereObjetivo() {
        return true;
    }

    // Solo los Pokemon de Agua que el jugador tiene en juego.
    @Override
    public List<ClasePokemon> getObjetivos(Jugador jugador) {
        List<ClasePokemon> aguas = new ArrayList<>();
        for (ClasePokemon p : jugador.getPokemonEnJuego()) {
            if (p.getTipo() == ClaseTipo.AGUA) {
                aguas.add(p);
            }
        }
        return aguas;
    }

    @Override
    public boolean activar(Jugador jugador, Partida partida, ClasePokemon objetivo) {
        if (objetivo == null || !getObjetivos(jugador).contains(objetivo)) {
            partida.anunciar("No tienes Pokemon de Agua en juego");
            return false;
        }
        for (int k = 0; k < 3; k++) {
            objetivo.adjuntarEnergia(ClaseTipo.AGUA);
        }
        partida.anunciar("Misty adjunta 3 energias de Agua a " + objetivo.getNombre());
        return true;
    }
}