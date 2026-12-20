package fr.miage.skull.client.controleur;

import fr.miage.skull.client.modele.ClassementModele;
import fr.miage.skull.client.modele.SessionModele;
import fr.miage.skull.client.proxy.LadderProxy;
import fr.miage.skull.client.vues.ClassementVue;

public class ClassementControleur {

    private final ClassementModele modele;
    private final SessionModele sessionModele;
    private final LadderProxy proxy;
    private final ClassementVue vue;

    public ClassementControleur(ClassementModele modele, SessionModele sessionModele,
                                LadderProxy proxy, ClassementVue vue) {
        this.modele = modele;
        this.sessionModele = sessionModele;
        this.proxy = proxy;
        this.vue = vue;
        this.vue.setControleur(this);
        charger();
    }

    public void charger() {
        proxy.classement(sessionModele.getSession().jeton())
                .subscribe(
                        joueurs -> {
                            modele.setClassement(joueurs);
                            vue.effacerMessage();
                        },
                        erreur -> vue.afficherErreur(erreur.getMessage())
                );
    }
}
