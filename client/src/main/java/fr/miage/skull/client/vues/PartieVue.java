package fr.miage.skull.client.vues;

import fr.miage.skull.client.controleur.PartieControleur;
import fr.miage.skull.client.dtos.DisqueDto;
import fr.miage.skull.client.dtos.GameStateDto;
import fr.miage.skull.client.dtos.MesDisquesDto;
import fr.miage.skull.client.dtos.PlayerGameDto;
import fr.miage.skull.client.dtos.SalonDto;
import fr.miage.skull.client.modele.PartieModele;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class PartieVue extends BorderPane {

    private static final long PREMIER_ID_IA = 1_000_000;

    private record Cible(long id, String nom) {
        @Override
        public String toString() {
            return nom + " (" + id + ")";
        }
    }

    private final PartieModele modele;
    private PartieControleur controleur;
    private int derniereEnchere;

    private final Label titre = new Label();
    private final Label infos = new Label();
    private final VBox joueurs = new VBox(8);
    private final Label message = new Label();

    private final Button poserFleur = new Button("Poser une fleur");
    private final Button poserCrane = new Button("Poser le crâne");
    private final Spinner<Integer> enchere = new Spinner<>(1, 24, 1);
    private final Button encherir = new Button("Enchérir");
    private final Button passer = new Button("Passer");
    private final ComboBox<Cible> cibleRevelation = new ComboBox<>();
    private final Button reveler = new Button("Retourner chez");
    private final ComboBox<Integer> slotAEnlever = new ComboBox<>();
    private final Button enlever = new Button("Enlever ce disque");
    private final ComboBox<Cible> cibleSignalement = new ComboBox<>();
    private final TextField raison = new TextField();
    private final Button signaler = new Button("Signaler");
    private final Button quitter = new Button("Quitter le salon");

    public PartieVue(PartieModele modele) {
        this.modele = modele;

        titre.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");
        VBox haut = new VBox(4, titre, infos);
        haut.setPadding(new Insets(10));
        setTop(haut);

        joueurs.setPadding(new Insets(10));
        ScrollPane centre = new ScrollPane(joueurs);
        centre.setFitToWidth(true);
        setCenter(centre);

        setRight(construireActions());

        message.setPadding(new Insets(6, 10, 10, 10));
        setBottom(message);

        modele.addPropertyChangeListener(evt -> actualiser());
        actualiser();
    }

    public void setControleur(PartieControleur controleur) {
        this.controleur = controleur;
    }

    public void bloquerCoups() {
        Platform.runLater(this::desactiverCoups);
    }

    public void debloquerCoups() {
        Platform.runLater(this::activerCoupsPossibles);
    }

    public void viderRaison() {
        Platform.runLater(raison::clear);
    }

    public void afficherInfo(String texte) {
        Platform.runLater(() -> {
            message.setStyle("-fx-text-fill: -couleur-info;");
            message.setText(texte);
        });
    }

    public void afficherErreur(String texte) {
        Platform.runLater(() -> {
            message.setStyle("-fx-text-fill: -couleur-erreur;");
            message.setText(texte);
        });
    }

    public void effacerMessage() {
        Platform.runLater(() -> message.setText(""));
    }

    private VBox construireActions() {
        poserFleur.setOnAction(e -> controleur.placer("FLEUR"));
        poserCrane.setOnAction(e -> controleur.placer("SKULL"));
        encherir.setOnAction(e -> controleur.encherir(enchere.getValue()));
        passer.setOnAction(e -> controleur.passer());
        reveler.setOnAction(e -> {
            if (cibleRevelation.getValue() != null) {
                controleur.reveler(cibleRevelation.getValue().id());
            }
        });
        enlever.setOnAction(e -> {
            if (slotAEnlever.getValue() != null) {
                controleur.enlever(slotAEnlever.getValue());
            }
        });
        signaler.setOnAction(e -> controleur.signaler(
                cibleSignalement.getValue() == null ? null : cibleSignalement.getValue().id(), raison.getText()));
        quitter.setOnAction(e -> controleur.quitter());

        poserFleur.setMaxWidth(Double.MAX_VALUE);
        poserCrane.setMaxWidth(Double.MAX_VALUE);
        enchere.setPrefWidth(80);
        raison.setPromptText("raison");

        VBox actions = new VBox(10,
                sousTitre("Placement"), poserFleur, poserCrane,
                sousTitre("Enchères"), new HBox(8, enchere, encherir, passer),
                sousTitre("Révélation"), new HBox(8, reveler, cibleRevelation),
                sousTitre("Fin de défi raté"), new HBox(8, slotAEnlever, enlever),
                new Separator(),
                sousTitre("Signaler un joueur"), new HBox(8, cibleSignalement, raison), signaler,
                new Separator(), quitter);
        actions.setPadding(new Insets(10));
        actions.setPrefWidth(380);
        actions.setMinWidth(380);
        return actions;
    }

    private void actualiser() {
        if (modele.getEtat() == null) {
            afficherSalon(modele.getSalon());
        } else {
            afficherEtat(modele.getEtat());
        }
        activerCoupsPossibles();
    }

    private void afficherSalon(SalonDto salon) {
        titre.setText("Salon " + salon.idSalon() + " - en attente de joueurs");
        infos.setText("Joueurs max : " + salon.nbMaxJoueur() + "   dont IA : " + salon.nbAi()
                + "   statut : " + salon.status()
                + "\nLa partie démarre automatiquement quand le salon est plein.");
        joueurs.getChildren().setAll(new Label("Partagez le numéro du salon (" + salon.idSalon()
                + ") : les autres joueurs le voient dans la liste des parties."));
    }

    private void afficherEtat(GameStateDto etat) {
        titre.setText("Partie " + etat.gameId() + (modele.estMonTour() ? " - à vous de jouer !" : ""));
        String texte = "Statut : " + etat.status()
                + "   Phase : " + (etat.statusCoup() == null ? "-" : etat.statusCoup())
                + "   Enchère en cours : " + etat.enchereEnCours();
        if (modele.estTerminee()) {
            texte += "\nPartie terminée - vainqueur : "
                    + (etat.vainqueurId() == null ? "aucun" : modele.nomJoueur(etat.vainqueurId()));
            quitter.setText("Retour au tableau de bord");
        } else {
            quitter.setText("Quitter la partie");
        }
        infos.setText(texte);

        List<Node> cartes = new ArrayList<>();
        cartes.add(maCarte(etat));
        for (PlayerGameDto joueur : etat.playerGames()) {
            cartes.add(carteJoueur(joueur, etat.idJoueurCourant()));
        }
        if (!disquesFinChallenge().isEmpty()) {
            cartes.add(carteFinChallenge());
        }
        joueurs.getChildren().setAll(cartes);

        mettreAJourChoix(etat);
        mettreAJourEnchere(etat.enchereEnCours());
    }

    private VBox maCarte(GameStateDto etat) {
        MesDisquesDto mesDisques = etat.mesDisques();
        boolean joue = etat.idJoueurCourant() == modele.getIdJoueur();
        Label nom = new Label("Vous (id " + modele.getIdJoueur() + ")" + (joue ? "   ◀ joue" : ""));
        nom.setStyle("-fx-font-weight: bold;");
        Label main = new Label("En main : " + mesDisques.nbDisquesEnMain()
                + (mesDisques.possedeSkull() ? " (dont le crâne)" : " (sans le crâne)"));
        return carte(joue ? "#e67e22" : "#bbbbbb", "#f4f9ff", nom, main);
    }

    private VBox carteJoueur(PlayerGameDto joueur, long idJoueurCourant) {
        boolean joue = joueur.playerId() == idJoueurCourant;
        Label nom = new Label(joueur.username() + " (id " + joueur.playerId() + ")" + (joue ? "   ◀ joue" : ""));
        nom.setStyle("-fx-font-weight: bold;");
        Label details = new Label("En main : " + joueur.disqueMain()
                + "   Défis réussis : " + joueur.manchesGagnees() + " / 2");
        FlowPane pile = new FlowPane(6, 6);
        for (DisqueDto disque : joueur.disques()) {
            pile.getChildren().add(etiquette(disque));
        }
        if (pile.getChildren().isEmpty()) {
            pile.getChildren().add(new Label("(pile vide)"));
        }
        return carte(joue ? "#e67e22" : "#bbbbbb", "white", nom, details, pile);
    }

    private VBox carteFinChallenge() {
        FlowPane disques = new FlowPane(6, 6);
        disquesFinChallenge().forEach((slot, disque) ->
                disques.getChildren().add(new Label("emplacement " + slot + " : " + typeDisque(disque))));
        return carte("#c0392b", "white", new Label("Défi raté : disques du joueur sanctionné"), disques);
    }

    private VBox carte(String bordure, String fond, Node... contenu) {
        VBox carte = new VBox(4, contenu);
        carte.setPadding(new Insets(8));
        carte.setStyle("-fx-border-color: " + bordure + "; -fx-border-radius: 6;"
                + " -fx-background-radius: 6; -fx-background-color: " + fond + ";");
        return carte;
    }

    private Label etiquette(DisqueDto disque) {
        String type = typeDisque(disque);
        String couleur = switch (type) {
            case "Fleur" -> "#c8e6c9";
            case "Crâne" -> "#ffcdd2";
            default -> "#e0e0e0";
        };
        Label label = new Label(type);
        label.setStyle("-fx-padding: 4 10; -fx-background-radius: 12; -fx-background-color: " + couleur + ";");
        return label;
    }

    private String typeDisque(DisqueDto disque) {
        if (disque.disqueType() == null) {
            return "?";
        }
        return "SKULL".equals(disque.disqueType()) ? "Crâne" : "Fleur";
    }

    private Map<Integer, DisqueDto> disquesFinChallenge() {
        GameStateDto etat = modele.getEtat();
        if (etat.dFinChallengeDTO() == null || etat.dFinChallengeDTO().disques() == null) {
            return Map.of();
        }
        return etat.dFinChallengeDTO().disques();
    }

    private void mettreAJourChoix(GameStateDto etat) {
        List<Cible> tous = new ArrayList<>();
        List<Cible> autresHumains = new ArrayList<>();
        tous.add(new Cible(modele.getIdJoueur(), "Vous"));
        for (PlayerGameDto joueur : etat.playerGames()) {
            Cible cible = new Cible(joueur.playerId(), joueur.username());
            tous.add(cible);
            if (cible.id() < PREMIER_ID_IA) {
                autresHumains.add(cible);
            }
        }
        remplacer(cibleRevelation, tous);
        remplacer(cibleSignalement, autresHumains);
        remplacer(slotAEnlever, new ArrayList<>(disquesFinChallenge().keySet()));
    }

    private <T> void remplacer(ComboBox<T> liste, List<T> valeurs) {
        if (liste.getItems().equals(valeurs)) {
            return;
        }
        T selection = liste.getValue();
        liste.getItems().setAll(valeurs);
        if (valeurs.contains(selection)) {
            liste.setValue(selection);
        } else {
            liste.setValue(valeurs.isEmpty() ? null : valeurs.get(0));
        }
    }

    private void mettreAJourEnchere(int enchereActuelle) {
        if (enchereActuelle < derniereEnchere) {
            enchere.getValueFactory().setValue(enchereActuelle + 1);
        } else if (enchereActuelle > 0) {
            enchere.getValueFactory().setValue(Math.max(enchere.getValue(), enchereActuelle + 1));
        }
        derniereEnchere = enchereActuelle;
    }

    private void activerCoupsPossibles() {
        desactiverCoups();
        GameStateDto etat = modele.getEtat();
        if (!modele.estMonTour() || etat.statusCoup() == null) {
            return;
        }
        switch (etat.statusCoup()) {
            case "PLACEMENT" -> {
                activer(poserFleur, enchere, encherir);
                poserCrane.setDisable(!etat.mesDisques().possedeSkull());
            }
            case "ENCHERE" -> activer(enchere, encherir, passer);
            case "REVELATION" -> activer(reveler, cibleRevelation);
            case "FIN_CHALLENGE" -> activer(enlever, slotAEnlever);
            default -> { }
        }
    }

    private void activer(Control... controles) {
        for (Control controle : controles) {
            controle.setDisable(false);
        }
    }

    private void desactiverCoups() {
        for (Control controle : List.of(poserFleur, poserCrane, enchere, encherir, passer,
                reveler, cibleRevelation, enlever, slotAEnlever)) {
            controle.setDisable(true);
        }
    }

    private Label sousTitre(String texte) {
        Label label = new Label(texte);
        label.setStyle("-fx-font-weight: bold; -fx-text-fill: -couleur-sous-titre;");
        return label;
    }
}
