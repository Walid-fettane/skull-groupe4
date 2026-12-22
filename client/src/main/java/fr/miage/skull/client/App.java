package fr.miage.skull.client;

import fr.miage.skull.client.controleur.AdministrationControleur;
import fr.miage.skull.client.controleur.BoutiqueControleur;
import fr.miage.skull.client.controleur.ClassementControleur;
import fr.miage.skull.client.controleur.ConnexionControleur;
import fr.miage.skull.client.controleur.HistoriqueControleur;
import fr.miage.skull.client.controleur.PartieControleur;
import fr.miage.skull.client.controleur.SalonsControleur;
import fr.miage.skull.client.controleur.TableauDeBordControleur;
import fr.miage.skull.client.dtos.SalonDto;
import fr.miage.skull.client.modele.AdministrationModele;
import fr.miage.skull.client.modele.BoutiqueModele;
import fr.miage.skull.client.modele.ClassementModele;
import fr.miage.skull.client.modele.HistoriqueModele;
import fr.miage.skull.client.modele.PartieModele;
import fr.miage.skull.client.modele.SalonsModele;
import fr.miage.skull.client.modele.SessionModele;
import fr.miage.skull.client.proxy.LadderProxy;
import fr.miage.skull.client.proxy.GameProxy;
import fr.miage.skull.client.proxy.MarketProxy;
import fr.miage.skull.client.proxy.PlayerProxy;
import fr.miage.skull.client.vues.AdministrationVue;
import fr.miage.skull.client.vues.BoutiqueVue;
import fr.miage.skull.client.vues.ClassementVue;
import fr.miage.skull.client.vues.ConnexionVue;
import fr.miage.skull.client.vues.HistoriqueVue;
import fr.miage.skull.client.vues.PartieVue;
import fr.miage.skull.client.vues.SalonsVue;
import fr.miage.skull.client.vues.TableauDeBordVue;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;

public class App extends Application {

    private Stage stage;
    private SessionModele sessionModele;
    private PlayerProxy playerProxy;
    private LadderProxy ladderProxy;
    private MarketProxy marketProxy;
    private GameProxy gameProxy;
    private PartieControleur partieControleur;

    @Override
    public void start(Stage stage) {
        this.stage = stage;
        playerProxy = new PlayerProxy(adresse("skull.player.url", "SKULL_PLAYER_URL", "http://localhost:8081"));
        ladderProxy = new LadderProxy(adresse("skull.ladder.url", "SKULL_LADDER_URL", "http://localhost:8083"));
        marketProxy = new MarketProxy(adresse("skull.market.url", "SKULL_MARKET_URL", "http://localhost:8084"));
        gameProxy = new GameProxy(adresse("skull.game.url", "SKULL_GAME_URL", "http://localhost:8082"));
        sessionModele = new SessionModele();
        sessionModele.addPropertyChangeListener(evt -> Platform.runLater(this::afficherEcranCourant));

        stage.setMinWidth(820);
        stage.setMinHeight(560);
        stage.getIcons().add(new Image("/crane-classique.png"));
        afficherConnexion();
        stage.show();
    }

    private void afficherEcranCourant() {
        if (sessionModele.getSession() == null) {
            afficherConnexion();
        } else {
            afficherTableauDeBord();
        }
    }

    private void afficherConnexion() {
        arreterPartie();
        ConnexionVue vue = new ConnexionVue();
        new ConnexionControleur(sessionModele, playerProxy, vue);
        changerVue(vue, "Skull - Connexion");
    }

    private void afficherTableauDeBord() {
        arreterPartie();
        TableauDeBordVue tableauDeBord = new TableauDeBordVue();
        new TableauDeBordControleur(sessionModele, tableauDeBord);

        SalonsModele salonsModele = new SalonsModele();
        SalonsVue salonsVue = new SalonsVue(salonsModele);
        new SalonsControleur(salonsModele, sessionModele, gameProxy, salonsVue, this::afficherPartie);
        tableauDeBord.ajouterOnglet("Parties", salonsVue);

        HistoriqueModele historiqueModele = new HistoriqueModele();
        HistoriqueVue historiqueVue = new HistoriqueVue(historiqueModele);
        new HistoriqueControleur(historiqueModele, sessionModele, ladderProxy, playerProxy, historiqueVue);
        tableauDeBord.ajouterOnglet("Mon historique", historiqueVue);

        ClassementModele classementModele = new ClassementModele();
        ClassementVue classementVue = new ClassementVue(classementModele);
        new ClassementControleur(classementModele, sessionModele, ladderProxy, classementVue);
        tableauDeBord.ajouterOnglet("Classement", classementVue);

        BoutiqueModele boutiqueModele = new BoutiqueModele();
        BoutiqueVue boutiqueVue = new BoutiqueVue(boutiqueModele);
        new BoutiqueControleur(boutiqueModele, sessionModele, marketProxy, boutiqueVue);
        tableauDeBord.ajouterOnglet("Boutique", boutiqueVue);

        if (sessionModele.getSession().admin()) {
            AdministrationModele administrationModele = new AdministrationModele();
            AdministrationVue administrationVue = new AdministrationVue(administrationModele);
            new AdministrationControleur(administrationModele, sessionModele, playerProxy, administrationVue);
            tableauDeBord.ajouterOnglet("Administration", administrationVue);
        }

        changerVue(tableauDeBord, "Skull - " + sessionModele.getSession().email());
    }

    private void afficherPartie(SalonDto salon) {
        arreterPartie();
        PartieModele partieModele = new PartieModele(salon, sessionModele.getSession().idJoueur());
        PartieVue partieVue = new PartieVue(partieModele);
        partieControleur = new PartieControleur(partieModele, sessionModele, gameProxy, playerProxy,
                partieVue, this::afficherTableauDeBord);
        changerVue(partieVue, "Skull - " + sessionModele.getSession().email() + " - salon " + salon.idSalon());
    }

    private void arreterPartie() {
        if (partieControleur != null) {
            partieControleur.arreter();
            partieControleur = null;
        }
    }

    @Override
    public void stop() {
        arreterPartie();
    }

    private void changerVue(Parent racine, String titre) {
        stage.setTitle(titre);
        if (stage.getScene() == null) {
            Scene scene = new Scene(racine, 960, 640);
            scene.getStylesheets().add("/style.css");
            stage.setScene(scene);
        } else {
            stage.getScene().setRoot(racine);
        }
    }

    private static String adresse(String propriete, String variable, String parDefaut) {
        String valeur = System.getProperty(propriete);
        if (valeur == null || valeur.isBlank()) {
            valeur = System.getenv(variable);
        }
        return valeur == null || valeur.isBlank() ? parDefaut : valeur;
    }

    public static void main(String[] args) {
        launch(args);
    }
}
