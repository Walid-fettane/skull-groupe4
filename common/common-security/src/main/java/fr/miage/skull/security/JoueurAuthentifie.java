package fr.miage.skull.security;

import java.security.Principal;

public record JoueurAuthentifie(Long idJoueur, String email) implements Principal {

    @Override
    public String getName() {
        return email;
    }
}
