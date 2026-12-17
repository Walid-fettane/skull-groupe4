package fr.miage.skull.exceptions;

// → 404 Not Found
public class IntrouvableException extends RuntimeException {
    public IntrouvableException(String message) {
        super(message);
    }
}
