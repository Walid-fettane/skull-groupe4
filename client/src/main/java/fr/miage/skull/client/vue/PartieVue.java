package fr.miage.skull.client.vue;

import com.fasterxml.jackson.databind.JsonNode;
import fr.miage.skull.client.SkullClientApp;
import fr.miage.skull.client.api.ApiClient;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Salle d'attente puis plateau de jeu.
 * Le client interroge le GameService toutes les 1,5 s (polling) pour afficher l'état à jour,
 * car les autres joueurs et les IA jouent pendant ce temps.
 */
public class PartieVue {

    private static final Duration INTERVALLE = Duration.millis(1500);

    private final SkullClientApp app;
    private final ApiClient api;
    private final long idSalon;
    private Long idGame;
    private JsonNode etat;

    private final BorderPane racine = new BorderPane();
    private final Label titre = new Label();
    private final Label infos = new Label();
    private final VBox joueurs = new VBox(8);
    private final Label message = new Label();
    private final VBox actions = new VBox(10);
    private final Timeline polling;

    // contrôles des coups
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
    private final Button quitter = new Button("Quitter");

    public PartieVue(SkullClientApp app, ApiClient api, long idSalon, Long idGame) {
        this.app = app;
        this.api = api;
        this.idSalon = idSalon;
        this.idGame = idGame;

        titre.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");
        VBox haut = new VBox(4, titre, infos);
        haut.setPadding(new Insets(10));
        racine.setTop(haut);

        ScrollPane centre = new ScrollPane(joueurs);
        centre.setFitToWidth(true);
        joueurs.setPadding(new Insets(10));
        racine.setCenter(centre);

        construireActions();
        actions.setPadding(new Insets(10));
        actions.setPrefWidth(380);
        actions.setMinWidth(380);
        enchere.setPrefWidth(80);
        racine.setRight(actions);

        message.setPadding(new Insets(6, 10, 10, 10));
        racine.setBottom(message);

        polling = new Timeline(new KeyFrame(INTERVALLE, e -> rafraichir()));
        polling.setCycleCount(Timeline.INDEFINITE);
        rafraichir();
        polling.play();
    }

    /** Branche chaque bouton sur son action et les range dans la colonne de droite. */
    private void construireActions() {
        poserFleur.setOnAction(e -> jouer("PLACER_DISQUE", "FLEUR", 1, 1, 1));
        poserCrane.setOnAction(e -> jouer("PLACER_DISQUE", "SKULL", 1, 1, 1));
        encherir.setOnAction(e -> jouer("ENCHERIR", null, 1, enchere.getValue(), 1));
        passer.setOnAction(e -> jouer("ENCHERE_PASSE", null, 1, 1, 1));
        reveler.setOnAction(e -> {
            Cible cible = cibleRevelation.getValue();
            if (cible != null) {
                jouer("REVELER", null, 1, 1, cible.id());
            }
        });
        enlever.setOnAction(e -> {
            Integer slot = slotAEnlever.getValue();
            if (slot != null) {
                jouer("CHOIX_DISQUE_A_ENLEVER", null, slot, 1, 1);
            }
        });

        Button signaler = new Button("Signaler");
        raison.setPromptText("raison");
        signaler.setOnAction(e -> signaler());

        quitter.setOnAction(e -> quitter());

        poserFleur.setMaxWidth(Double.MAX_VALUE);
        poserCrane.setMaxWidth(Double.MAX_VALUE);
        actions.getChildren().addAll(
                sousTitre("Placement"), poserFleur, poserCrane,
                sousTitre("Enchères"), new HBox(8, enchere, encherir, passer),
                sousTitre("Révélation"), new HBox(8, reveler, cibleRevelation),
                sousTitre("Fin de défi raté"), new HBox(8, slotAEnlever, enlever),
                new Separator(),
                sousTitre("Signaler un joueur"), new HBox(8, cibleSignalement, raison), signaler,
                new Separator(), quitter);
        activerCoups(false);
    }

    // ---------- mise à jour de l'affichage ----------

    /** Appelée toutes les 1,5 s : demande le salon (en attente) ou la partie (commencée). */
    private void rafraichir() {
        if (idGame == null) {
            Ui.executer(() -> api.getSalon(idSalon), this::afficherSalon, this::afficherErreur);
        } else {
            Ui.executer(() -> api.etatPartie(idGame), this::afficherEtat, this::afficherErreur);
        }
    }

    /** Salle d'attente : on attend que le salon soit plein et que le GameService crée la partie. */
    private void afficherSalon(JsonNode salon) {
        if (salon.path("idGame").isNumber()) {
            idGame = salon.path("idGame").asLong();
            rafraichir();
            return;
        }
        titre.setText("Salon " + idSalon + " - en attente de joueurs");
        infos.setText("Joueurs max : " + salon.path("nbMaxJoueur").asText() + "   dont IA : "
                + salon.path("nbAi").asText() + "   statut : " + salon.path("status").asText()
                + "\nLa partie démarre automatiquement quand le salon est plein.");
        joueurs.getChildren().setAll(new Label("Partagez le numéro du salon (" + idSalon
                + ") : les autres joueurs le voient dans la liste des parties."));
        activerCoups(false);
        quitter.setText("Quitter le salon");
    }

    /** Met à jour tout l'écran avec l'état de la partie envoyé par le GameService. */
    private void afficherEtat(JsonNode nouvelEtat) {
        // on garde l'enchère d'avant pour la comparer à la nouvelle
        int ancienneEnchere = etat == null ? 0 : etat.path("enchereEnCours").asInt();
        etat = nouvelEtat;
        int enchereActuelle = etat.path("enchereEnCours").asInt();
        long moi = api.getSession().idJoueur();
        String statut = etat.path("status").asText();
        String phase = etat.path("statusCoup").asText("");
        long courant = etat.path("idJoueurCourant").asLong();
        boolean enCours = "EN_COURS".equals(statut);
        boolean monTour = enCours && courant == moi;

        // le texte en haut de l'écran
        titre.setText("Partie " + idGame + (monTour ? " - à vous de jouer !" : ""));
        JsonNode mesDisques = etat.path("mesDisques");
        StringBuilder texte = new StringBuilder()
                .append("Statut : ").append(statut)
                .append("   Phase : ").append(phase.isEmpty() ? "-" : phase)
                .append("   Enchère en cours : ").append(etat.path("enchereEnCours").asInt())
                .append("\nMes disques en main : ").append(mesDisques.path("nbDisquesEnMain").asInt())
                .append(mesDisques.path("possedeSkull").asBoolean() ? " (dont le crâne)" : " (plus de crâne)");
        if ("TERMINE".equals(statut)) {
            // partie finie : on affiche le vainqueur et on arrête d'interroger le serveur
            long vainqueur = etat.path("vainqueurId").asLong(-1);
            texte.append("\nPartie terminée - vainqueur : ")
                    .append(vainqueur == moi ? "vous !" : nomJoueur(vainqueur));
            polling.stop();
            quitter.setText("Retour au tableau de bord");
        } else {
            quitter.setText("Quitter la partie (une IA vous remplace)");
        }
        infos.setText(texte.toString());

        afficherJoueurs(moi, courant);
        mettreAJourChoix(moi);

        // on désactive tout, puis on active seulement les boutons utiles pour cette phase
        activerCoups(false);
        if (monTour) {
            switch (phase) {
                case "PLACEMENT" -> {
                    poserFleur.setDisable(false);
                    poserCrane.setDisable(!mesDisques.path("possedeSkull").asBoolean());
                    encherir.setDisable(false);
                    enchere.setDisable(false);
                }
                case "ENCHERE" -> {
                    encherir.setDisable(false);
                    enchere.setDisable(false);
                    passer.setDisable(false);
                }
                case "REVELATION" -> {
                    reveler.setDisable(false);
                    cibleRevelation.setDisable(false);
                }
                case "FIN_CHALLENGE" -> {
                    enlever.setDisable(false);
                    slotAEnlever.setDisable(false);
                }
                default -> { }
            }
        }
        if (enchereActuelle < ancienneEnchere) {
            // l'enchère a baissé : c'est une nouvelle manche, on remet le champ au minimum
            enchere.getValueFactory().setValue(enchereActuelle + 1);
        } else if (enCours && enchereActuelle > 0) {
            // même manche : on propose au moins 1 de plus que l'enchère en cours
            enchere.getValueFactory().setValue(Math.max(enchere.getValue(), enchereActuelle + 1));
        }
    }

    /** Une carte par joueur : sa pile (disques retournés ou cachés), ses disques en main, ses points. */
    private void afficherJoueurs(long moi, long courant) {
        List<Parent> cartes = new ArrayList<>();
        // le GameService n'envoie pas le joueur qui demande dans playerGames : on ajoute sa carte
        JsonNode mesDisques = etat.path("mesDisques");
        Label moiNom = new Label("Vous (id " + moi + ")" + (moi == courant ? "   ◀ joue" : ""));
        moiNom.setStyle("-fx-font-weight: bold;");
        VBox maCarte = new VBox(4, moiNom, new Label("En main : " + mesDisques.path("nbDisquesEnMain").asInt()
                + (mesDisques.path("possedeSkull").asBoolean() ? " (dont le crâne)" : " (plus de crâne)")));
        maCarte.setPadding(new Insets(8));
        maCarte.setStyle("-fx-border-color: " + (moi == courant ? "#e67e22" : "#bbbbbb")
                + "; -fx-border-radius: 6; -fx-background-radius: 6; -fx-background-color: #f4f9ff;");
        cartes.add(maCarte);
        for (JsonNode joueur : etat.path("playerGames")) {
            long id = joueur.path("playerId").asLong();
            FlowPane pile = new FlowPane(6, 6);
            for (JsonNode disque : joueur.path("disques")) {
                pile.getChildren().add(disque(disque));
            }
            if (pile.getChildren().isEmpty()) {
                pile.getChildren().add(new Label("(pile vide)"));
            }
            Label nom = new Label(joueur.path("username").asText() + " (id " + id + ")"
                    + (id == moi ? " - vous" : "") + (id == courant ? "   ◀ joue" : ""));
            nom.setStyle("-fx-font-weight: bold;");
            Label details = new Label("En main : " + joueur.path("disqueMain").asInt()
                    + "   Défis réussis : " + joueur.path("manchesGagnees").asInt() + " / 2");
            VBox carte = new VBox(4, nom, details, pile);
            carte.setPadding(new Insets(8));
            carte.setStyle("-fx-border-color: " + (id == courant ? "#e67e22" : "#bbbbbb")
                    + "; -fx-border-radius: 6; -fx-background-radius: 6; -fx-background-color: "
                    + (id == moi ? "#f4f9ff" : "white") + ";");
            cartes.add(carte);
        }
        JsonNode finChallenge = etat.path("dFinChallengeDTO").path("disques");
        if (finChallenge.isObject() && finChallenge.size() > 0) {
            FlowPane disques = new FlowPane(6, 6);
            finChallenge.fields().forEachRemaining(e ->
                    disques.getChildren().add(new Label("emplacement " + e.getKey() + " : "
                            + typeDisque(e.getValue()))));
            VBox carte = new VBox(4, new Label("Défi raté : disques du joueur sanctionné"), disques);
            carte.setPadding(new Insets(8));
            carte.setStyle("-fx-border-color: #c0392b; -fx-border-radius: 6;");
            cartes.add(carte);
        }
        joueurs.getChildren().setAll(cartes);
    }

    private Label disque(JsonNode disque) {
        String type = typeDisque(disque);
        Label label = new Label(type);
        String couleur = switch (type) {
            case "Fleur" -> "#c8e6c9";
            case "Crâne" -> "#ffcdd2";
            default -> "#e0e0e0";
        };
        label.setStyle("-fx-padding: 4 10; -fx-background-radius: 12; -fx-background-color: " + couleur + ";");
        return label;
    }

    private String typeDisque(JsonNode disque) {
        String type = disque.path("disqueType").asText("");
        boolean visible = disque.path("revele").asBoolean() || !type.isEmpty();
        if (!visible || type.isEmpty()) {
            return "?";
        }
        return "SKULL".equals(type) ? "Crâne" : "Fleur";
    }

    /** Remplit les listes déroulantes (joueurs ciblables, emplacements) sans perdre la sélection. */
    private void mettreAJourChoix(long moi) {
        List<Cible> tous = new ArrayList<>();
        List<Cible> autresHumains = new ArrayList<>();
        tous.add(new Cible(moi, "Vous"));
        for (JsonNode joueur : etat.path("playerGames")) {
            Cible cible = new Cible(joueur.path("playerId").asLong(), joueur.path("username").asText());
            tous.add(cible);
            if (cible.id() != moi && cible.id() < 1_000_000) { // les IA ont un id >= 1 000 000
                autresHumains.add(cible);
            }
        }
        remplacer(cibleRevelation, tous);
        remplacer(cibleSignalement, autresHumains);

        List<Integer> slots = new ArrayList<>();
        Iterator<String> cles = etat.path("dFinChallengeDTO").path("disques").fieldNames();
        while (cles.hasNext()) {
            slots.add(Integer.parseInt(cles.next()));
        }
        remplacer(slotAEnlever, slots);
    }

    private static <T> void remplacer(ComboBox<T> combo, List<T> valeurs) {
        if (combo.getItems().equals(valeurs)) {
            return;
        }
        T selection = combo.getValue();
        combo.getItems().setAll(valeurs);
        combo.setValue(valeurs.contains(selection) ? selection : (valeurs.isEmpty() ? null : valeurs.get(0)));
    }

    private String nomJoueur(long id) {
        if (etat != null) {
            for (JsonNode joueur : etat.path("playerGames")) {
                if (joueur.path("playerId").asLong() == id) {
                    return joueur.path("username").asText();
                }
            }
        }
        return "joueur " + id;
    }

    private void activerCoups(boolean actif) {
        for (Control c : List.of(poserFleur, poserCrane, enchere, encherir, passer,
                reveler, cibleRevelation, enlever, slotAEnlever)) {
            c.setDisable(!actif);
        }
    }

    // ---------- actions ----------

    /** Envoie un coup au GameService, puis affiche le nouvel état (ou l'erreur). */
    private void jouer(String coup, String disque, int slot, int nb, long cible) {
        activerCoups(false);
        Ui.executer(() -> api.jouerCoup(idGame, coup, disque, slot, nb, cible),
                e -> {
                    message.setText("");
                    afficherEtat(e);
                },
                this::afficherErreur);
    }

    /** Envoie un signalement au PlayerService. */
    private void signaler() {
        Cible cible = cibleSignalement.getValue();
        if (idGame == null || cible == null) {
            Ui.erreur(message, "Choisissez un joueur à signaler");
            return;
        }
        if (raison.getText().isBlank()) {
            Ui.erreur(message, "Indiquez une raison");
            return;
        }
        Ui.executer(() -> {
                    api.signaler(cible.id(), idGame, raison.getText().trim());
                    return null;
                },
                ok -> {
                    raison.clear();
                    Ui.info(message, "Signalement envoyé, la partie continue.");
                },
                this::afficherErreur);
    }

    /** Quitte la partie et revient au tableau de bord. */
    private void quitter() {
        boolean termine = etat != null && "TERMINE".equals(etat.path("status").asText());
        if (termine) {
            app.afficherTableauDeBord();
            return;
        }
        Ui.executer(() -> {
                    api.quitterSalon(idSalon);
                    return null;
                },
                ok -> app.afficherTableauDeBord(),
                e -> {
                    afficherErreur(e);
                    app.afficherTableauDeBord();
                });
    }

    private void afficherErreur(Exception e) {
        Ui.erreur(message, e.getMessage());
    }

    /** Petit titre doré au-dessus de chaque groupe de boutons. La couleur vient de style.css. */
    private static Label sousTitre(String texte) {
        Label label = new Label(texte);
        label.setStyle("-fx-font-weight: bold; -fx-text-fill: -couleur-sous-titre;");
        return label;
    }

    /** Arrête le polling quand on quitte l'écran. */
    public void arreter() {
        polling.stop();
    }

    public Parent getRacine() {
        return racine;
    }

    /** Joueur proposé dans une liste déroulante. */
    private record Cible(long id, String nom) {
        @Override
        public String toString() {
            return nom + " (" + id + ")";
        }
    }
}