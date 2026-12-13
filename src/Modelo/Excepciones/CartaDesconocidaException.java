package Modelo.Excepciones;

public class CartaDesconocidaException extends Exception {
    private static final long serialVersionUID = 1L;
    public CartaDesconocidaException(String mensaje) { 
        super(mensaje); 
    }
}
