package fr.miage.skull.client.controleur;

import fr.miage.skull.client.modele.AdministrationModele;
import fr.miage.skull.client.modele.SessionModele;
import fr.miage.skull.client.proxy.PlayerProxy;
import fr.miage.skull.client.vues.AdministrationVue;

public class AdministrationControleur {

    private final AdministrationModele modele;
    private final SessionModele sessionModele;
    private final PlayerProxy proxy;
    private final AdministrationVue vue;

    public AdministrationControleur(AdministrationModele modele, SessionModele sessionModele,
                                    PlayerProxy proxy, AdministrationVue vue) {
        this.modele = modele;
        this.sessionModele = sessionModele;
        this.proxy = proxy;
        this.vue = vue;
        this.vue.setControleur(this);
        charger();
    }

    public void charger() {
        vue.effacerMessage();
        chargerSignalements();
    }

    public void bannir(long idJoueur) {
        changerStatut(idJoueur, "BANNI");
    }

    public void reactiver(long idJoueur) {
        changerStatut(idJoueur, "ACTIF");
    }

    private void changerStatut(long idJoueur, String statut) {
        proxy.changerStatut(idJoueur, statut, jeton())
                .subscribe(
                        joueur -> {
                            vue.afficherInfo("Joueur " + joueur.idJoueur() + " : " + joueur.statut());
                            chargerSignalements();
                        },
                        erreur -> vue.afficherErreur(erreur.getMessage())
                );
    }

    private void chargerSignalements() {
        proxy.signalements(jeton())
                .subscribe(
                        modele::setSignalements,
                        erreur -> vue.afficherErreur(erreur.getMessage())
                );
    }

    private String jeton() {
        return sessionModele.getSession().jeton();
    }
}
