package fr.miage.skull.client.controleur;

import fr.miage.skull.client.dtos.DemandeSalonDto;
import fr.miage.skull.client.dtos.SalonDto;
import fr.miage.skull.client.modele.SalonsModele;
import fr.miage.skull.client.modele.Session;
import fr.miage.skull.client.modele.SessionModele;
import fr.miage.skull.client.proxy.GameProxy;
import fr.miage.skull.client.vues.SalonsVue;
import javafx.application.Platform;

import java.util.function.Consumer;

public class SalonsControleur {

    private final SalonsModele modele;
    private final SessionModele sessionModele;
    private final GameProxy proxy;
    private final SalonsVue vue;
    private final Consumer<SalonDto> ouvrirPartie;

    public SalonsControleur(SalonsModele modele, SessionModele sessionModele,
                            GameProxy proxy, SalonsVue vue, Consumer<SalonDto> ouvrirPartie) {
        this.modele = modele;
        this.sessionModele = sessionModele;
        this.proxy = proxy;
        this.vue = vue;
        this.ouvrirPartie = ouvrirPartie;
        this.vue.setControleur(this);
        charger();
    }

    public void charger() {
        vue.effacerMessage();
        proxy.salons(sessionModele.getSession().jeton())
                .subscribe(
                        modele::setSalons,
                        erreur -> vue.afficherErreur(erreur.getMessage())
                );
    }

    public void creer(int nbMaxJoueur, int nbAi) {
        if (nbAi + 1 > nbMaxJoueur) {
            vue.afficherErreur("Trop d'IA : il faut au moins une place pour vous");
            return;
        }
        Session session = sessionModele.getSession();
        proxy.creerSalon(new DemandeSalonDto(session.idJoueur(), nbMaxJoueur, nbAi), session.jeton())
                .subscribe(
                        this::entrer,
                        erreur -> vue.afficherErreur(erreur.getMessage())
                );
    }

    public void rejoindre(SalonDto salon) {
        proxy.rejoindreSalon(salon.idSalon(), sessionModele.getSession().jeton())
                .subscribe(
                        this::entrer,
                        erreur -> vue.afficherErreur(erreur.getMessage())
                );
    }

    private void entrer(SalonDto salon) {
        Platform.runLater(() -> ouvrirPartie.accept(salon));
    }
}
