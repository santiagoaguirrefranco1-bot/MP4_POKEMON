package Modelo.Excepciones;

public class AccionNoPermitidaException extends Exception {
    private static final long serialVersionUID = 1L;
    public AccionNoPermitidaException(String mensaje) { 
        super(mensaje); 
    }
}
