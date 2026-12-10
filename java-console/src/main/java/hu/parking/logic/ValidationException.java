package hu.parking.logic;

// Hibás felhasználói adat esetén dobjuk; az üzenet magyar, a UI kiírja
public class ValidationException extends RuntimeException {

    public ValidationException(String message) {
        super(message);
    }
}
