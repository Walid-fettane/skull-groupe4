package fr.miage.skull.client.controleur;

import fr.miage.skull.client.modele.HistoriqueModele;
import fr.miage.skull.client.modele.Session;
import fr.miage.skull.client.modele.SessionModele;
import fr.miage.skull.client.proxy.LadderProxy;
import fr.miage.skull.client.vues.HistoriqueVue;

public class HistoriqueControleur {

    private final HistoriqueModele modele;
    private final SessionModele sessionModele;
    private final LadderProxy proxy;
    private final HistoriqueVue vue;

    public HistoriqueControleur(HistoriqueModele modele, SessionModele sessionModele,
                                LadderProxy proxy, HistoriqueVue vue) {
        this.modele = modele;
        this.sessionModele = sessionModele;
        this.proxy = proxy;
        this.vue = vue;
        this.vue.setControleur(this);
        charger();
    }

    public void charger() {
        Session session = sessionModele.getSession();
        proxy.historique(session.idJoueur(), session.jeton())
                .subscribe(
                        parties -> {
                            modele.setParties(parties);
                            vue.effacerMessage();
                        },
                        erreur -> vue.afficherErreur(erreur.getMessage())
                );
    }
}
