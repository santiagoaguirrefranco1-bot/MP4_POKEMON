package Modelo;

public class InvestigacionProfesor extends Soporte {
    public InvestigacionProfesor() {
        super("Investigacion del Profesor");
    }

    @Override
    public boolean activar(Jugador jugador, Partida partida, ClasePokemon objetivo) {
        jugador.descartarMano();
        jugador.robar();
        jugador.robar();
        partida.anunciar(jugador.getNombre() + " descarta tu mano y roba 2 cartas");
        return true;
    }
}