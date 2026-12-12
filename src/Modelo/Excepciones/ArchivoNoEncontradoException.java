package Modelo.Excepciones;

public class ArchivoNoEncontradoException extends PersistenciaException {
    private static final long serialVersionUID = 1L;
    public ArchivoNoEncontradoException(String mensaje) {
        super(mensaje); 
    }
}
