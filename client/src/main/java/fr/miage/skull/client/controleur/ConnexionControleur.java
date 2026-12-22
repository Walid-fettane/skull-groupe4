package fr.miage.skull.client.controleur;

import fr.miage.skull.client.dtos.IdentifiantsDto;
import fr.miage.skull.client.modele.Session;
import fr.miage.skull.client.modele.SessionModele;
import fr.miage.skull.client.proxy.PlayerProxy;
import fr.miage.skull.client.vues.ConnexionVue;

public class ConnexionControleur {

    private final SessionModele modele;
    private final PlayerProxy proxy;
    private final ConnexionVue vue;

    public ConnexionControleur(SessionModele modele, PlayerProxy proxy, ConnexionVue vue) {
        this.modele = modele;
        this.proxy = proxy;
        this.vue = vue;
        this.vue.setControleur(this);
    }

    public void connecter(String email, String motDePasse) {
        if (!champsRemplis(email, motDePasse)) {
            return;
        }
        vue.afficherInfo("Connexion...");
        proxy.connecter(new IdentifiantsDto(email.trim(), motDePasse))
                .map(Session::depuisReponseLogin)
                .subscribe(
                        modele::setSession,
                        erreur -> vue.afficherErreur(erreur.getMessage())
                );
    }

    public void inscrire(String email, String motDePasse) {
        if (!champsRemplis(email, motDePasse)) {
            return;
        }
        if (!email.trim().matches("[^@\\s]+@[^@\\s]+")) {
            vue.afficherErreur("L'email n'est pas valide (exemple : nom@domaine.fr)");
            return;
        }
        proxy.inscrire(new IdentifiantsDto(email.trim(), motDePasse))
                .subscribe(
                        joueur -> vue.afficherInfo("Compte créé, vous pouvez vous connecter."),
                        erreur -> vue.afficherErreur(erreur.getMessage())
                );
    }

    private boolean champsRemplis(String email, String motDePasse) {
        if (email == null || email.isBlank() || motDePasse == null || motDePasse.isBlank()) {
            vue.afficherErreur("Email et mot de passe obligatoires");
            return false;
        }
        return true;
    }
}
