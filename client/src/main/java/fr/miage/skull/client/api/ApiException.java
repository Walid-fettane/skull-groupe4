package fr.miage.skull.client.api;

/** Erreur renvoyée par un service (code HTTP >= 400) ou service injoignable. */
public class ApiException extends Exception {

    private static final long serialVersionUID = 1L;

    private final int statut;

    public ApiException(int statut, String message) {
        super(message);
        this.statut = statut;
    }

    /** Code HTTP, ou 0 si le service n'a pas répondu. */
    public int getStatut() {
        return statut;
    }
}
