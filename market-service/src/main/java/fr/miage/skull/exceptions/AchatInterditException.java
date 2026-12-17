package fr.miage.skull.exceptions;

// → 403 Forbidden
public class AchatInterditException extends RuntimeException {
    public AchatInterditException() {
        super("Cet achat appartient à un autre joueur");
    }
}
