package Modelo;

public class Pokeball extends Objeto {
    public Pokeball() {
        super("Poke ball");
    }

    @Override
    public boolean activar(Jugador jugador, Partida partida, ClasePokemon objetivo) {
        ClasePokemon encontrado = jugador.getMazo().sacarPokemonBasico();
        if (encontrado == null) {
            partida.anunciar("No quedan Pokemon basicos en el mazo");
            return false;
        }
        jugador.agregarAMano(encontrado);
        jugador.getMazo().barajar();
        partida.anunciar("Encontraste a " + encontrado.getNombre() + " y lo pones en tu mano");
        return true;
    }
}