package fr.miage.skull.exceptions;

public class JoueurIntrouvableException extends RuntimeException {
    public JoueurIntrouvableException(Long id) {
        super("Joueur " + id + " introuvable");
    }
    public JoueurIntrouvableException(String email) {
        super("Joueur " + email + " introuvable");
    }
}
