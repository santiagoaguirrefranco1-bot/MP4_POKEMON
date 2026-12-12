package Modelo.Excepciones;

public class MazoInvalidoException extends Exception {
    private static final long serialVersionUID = 1L;
    public MazoInvalidoException(String mensaje) { 
        super(mensaje); 
    }
}
