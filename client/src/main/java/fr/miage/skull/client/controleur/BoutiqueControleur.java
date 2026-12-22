package fr.miage.skull.client.controleur;

import fr.miage.skull.client.dtos.AchatDto;
import fr.miage.skull.client.modele.BoutiqueModele;
import fr.miage.skull.client.modele.SessionModele;
import fr.miage.skull.client.proxy.MarketProxy;
import fr.miage.skull.client.proxy.ProxyException;
import fr.miage.skull.client.vues.BoutiqueVue;

public class BoutiqueControleur {

    private final BoutiqueModele modele;
    private final SessionModele sessionModele;
    private final MarketProxy proxy;
    private final BoutiqueVue vue;

    public BoutiqueControleur(BoutiqueModele modele, SessionModele sessionModele,
                              MarketProxy proxy, BoutiqueVue vue) {
        this.modele = modele;
        this.sessionModele = sessionModele;
        this.proxy = proxy;
        this.vue = vue;
        this.vue.setControleur(this);
        charger();
    }

    public void charger() {
        vue.effacerMessage();
        chargerApparences();
    }

    public void acheter(long idApparence) {
        vue.effacerMessage();
        proxy.commencerAchat(idApparence, jeton())
                .subscribe(
                        achat -> {
                            modele.setAchatEnCours(achat);
                            vue.afficherCalcul(achat.operation());
                        },
                        erreur -> vue.afficherErreur(erreur.getMessage())
                );
    }

    public void valider(String saisie) {
        AchatDto achat = modele.getAchatEnCours();
        if (achat == null) {
            return;
        }
        int reponse;
        try {
            reponse = Integer.parseInt(saisie.trim());
        } catch (NumberFormatException e) {
            vue.afficherErreur("Entrez un nombre");
            return;
        }
        proxy.validerAchat(achat.idAchat(), reponse, jeton())
                .subscribe(
                        valide -> {
                            terminerAchat();
                            vue.afficherInfo("Bravo, apparence débloquée pour tous les joueurs !");
                            chargerApparences();
                        },
                        this::traiterErreurValidation
                );
    }

    public String urlImage(String nomFichier) {
        return proxy.urlImage(nomFichier);
    }

    private void traiterErreurValidation(Throwable erreur) {
        if (erreur instanceof ProxyException e && e.getStatut() == 422) {
            terminerAchat();
            vue.afficherErreur("Mauvaise réponse, cliquez sur Acheter pour réessayer");
        } else {
            vue.afficherErreur(erreur.getMessage());
        }
    }

    private void terminerAchat() {
        modele.setAchatEnCours(null);
        vue.cacherCalcul();
    }

    private void chargerApparences() {
        proxy.apparences(jeton())
                .subscribe(
                        modele::setApparences,
                        erreur -> vue.afficherErreur(erreur.getMessage())
                );
    }

    private String jeton() {
        return sessionModele.getSession().jeton();
    }
}
