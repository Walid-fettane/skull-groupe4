package fr.miage.skull.exceptions;

public class SignalementDejaExistantException extends RuntimeException {
    public SignalementDejaExistantException() {
        super("Ce joueur a déjà été signalé pour cette partie");
    }
}
