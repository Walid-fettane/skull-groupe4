package fr.miage.skull.client.controleur;

import fr.miage.skull.client.modele.Session;
import fr.miage.skull.client.modele.SessionModele;
import fr.miage.skull.client.vues.TableauDeBordVue;

public class TableauDeBordControleur {

    private final SessionModele modele;
    private final TableauDeBordVue vue;

    public TableauDeBordControleur(SessionModele modele, TableauDeBordVue vue) {
        this.modele = modele;
        this.vue = vue;
        this.vue.setControleur(this);
        Session session = modele.getSession();
        vue.afficherUtilisateur("Connecté : " + session.email() + " (id " + session.idJoueur() + ")"
                + (session.admin() ? " - administrateur" : ""));
    }

    public void deconnecter() {
        modele.deconnecter();
    }
}
