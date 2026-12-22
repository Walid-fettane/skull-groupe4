package fr.miage.skull.client.controleur;

import fr.miage.skull.client.dtos.DemandeSalonDto;
import fr.miage.skull.client.dtos.SalonDto;
import fr.miage.skull.client.modele.SalonsModele;
import fr.miage.skull.client.modele.Session;
import fr.miage.skull.client.modele.SessionModele;
import fr.miage.skull.client.proxy.GameProxy;
import fr.miage.skull.client.vues.SalonsVue;

public class SalonsControleur {

    private final SalonsModele modele;
    private final SessionModele sessionModele;
    private final GameProxy proxy;
    private final SalonsVue vue;

    public SalonsControleur(SalonsModele modele, SessionModele sessionModele,
                            GameProxy proxy, SalonsVue vue) {
        this.modele = modele;
        this.sessionModele = sessionModele;
        this.proxy = proxy;
        this.vue = vue;
        this.vue.setControleur(this);
        charger();
    }

    public void charger() {
        vue.effacerMessage();
        chargerSalons();
    }

    public void creer(int nbMaxJoueur, int nbAi) {
        if (nbAi + 1 > nbMaxJoueur) {
            vue.afficherErreur("Trop d'IA : il faut au moins une place pour vous");
            return;
        }
        Session session = sessionModele.getSession();
        proxy.creerSalon(new DemandeSalonDto(session.idJoueur(), nbMaxJoueur, nbAi), session.jeton())
                .subscribe(
                        salon -> entrer(salon, "créé"),
                        erreur -> vue.afficherErreur(erreur.getMessage())
                );
    }

    public void rejoindre(SalonDto salon) {
        proxy.rejoindreSalon(salon.idSalon(), sessionModele.getSession().jeton())
                .subscribe(
                        rejoint -> entrer(rejoint, "rejoint"),
                        erreur -> vue.afficherErreur(erreur.getMessage())
                );
    }

    private void entrer(SalonDto salon, String action) {
        String suite = salon.idGame() == null
                ? ", en attente d'autres joueurs"
                : ", la partie " + salon.idGame() + " commence";
        vue.afficherInfo("Salon " + salon.idSalon() + " " + action + suite);
        chargerSalons();
    }

    private void chargerSalons() {
        proxy.salons(sessionModele.getSession().jeton())
                .subscribe(
                        modele::setSalons,
                        erreur -> vue.afficherErreur(erreur.getMessage())
                );
    }
}
