package fr.miage.skull.exceptions;

// → 409 Conflict
public class ConflitException extends RuntimeException {
    public ConflitException(String message) {
        super(message);
    }
}
