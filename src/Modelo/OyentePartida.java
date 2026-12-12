package Modelo;

// el modelo avisa lo que pasa y no sabe quien escucha
// puede ser una ventana, una consola, un archivo de registro
public interface OyentePartida {
    void alOcurrirEvento(String mensaje);
}
