package fr.miage.skull.client.vue;

import com.fasterxml.jackson.databind.JsonNode;
import fr.miage.skull.client.SkullClientApp;
import fr.miage.skull.client.api.ApiClient;
import fr.miage.skull.client.api.ApiException;
import fr.miage.skull.client.api.Session;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * Écran principal après la connexion, avec plusieurs onglets :
 * parties, historique, classement, boutique et, pour l'admin, les signalements.
 */
public class TableauDeBordVue {

    private final SkullClientApp app;
    private final ApiClient api;

    // BorderPane : l'en-tête en haut, les onglets au centre, le message en bas
    private final BorderPane racine = new BorderPane();
    private final Label message = new Label();

    // un tableau par onglet, rempli avec le JSON reçu des services
    private final TableView<JsonNode> salons = new TableView<>();
    private final TableView<JsonNode> historique = new TableView<>();
    private final TableView<JsonNode> classement = new TableView<>();
    private final TableView<JsonNode> signalements = new TableView<>();

    public TableauDeBordVue(SkullClientApp app, ApiClient api) {
        this.app = app;
        this.api = api;
        Session session = api.getSession();

        // en-tête : qui est connecté, et le bouton Déconnexion
        Label utilisateur = new Label("Connecté : " + session.email() + " (id " + session.idJoueur() + ")"
                + (session.admin() ? " - administrateur" : ""));
        Region espace = new Region(); // espace vide qui pousse le bouton à droite
        HBox.setHgrow(espace, Priority.ALWAYS);
        Button deconnexion = new Button("Déconnexion");
        deconnexion.setOnAction(e -> app.afficherConnexion());
        HBox entete = new HBox(10, utilisateur, espace, deconnexion);
        entete.setAlignment(Pos.CENTER_LEFT);
        entete.setPadding(new Insets(10));

        // les onglets visibles par tous les joueurs
        TabPane onglets = new TabPane(
                onglet("Parties", ongletSalons()),
                onglet("Mon historique", ongletHistorique()),
                onglet("Classement", ongletClassement()),
                // la boutique a sa propre classe, car elle a son propre service
                onglet("Boutique", new BoutiqueVue(api).getRacine()));
        // l'onglet Administration n'apparaît que pour l'admin (le serveur vérifie aussi ce droit)
        if (session.admin()) {
            onglets.getTabs().add(onglet("Administration", ongletAdmin()));
        }

        racine.setTop(entete);
        racine.setCenter(onglets);
        message.setPadding(new Insets(6, 10, 10, 10));
        racine.setBottom(message);

        // on remplit les tableaux dès l'ouverture
        chargerSalons();
        chargerHistorique();
        chargerClassement();
        if (session.admin()) {
            chargerSignalements();
        }
    }

    // ---------- Parties / salons ----------

    /** Onglet Parties : la liste des salons ouverts, et la création d'une partie. */
    private VBox ongletSalons() {
        // pour chaque colonne : le titre affiché, puis le nom du champ dans le JSON
        salons.getColumns().add(Ui.colonne("Salon", "idSalon"));
        salons.getColumns().add(Ui.colonne("Créateur", "idCreateur"));
        salons.getColumns().add(Ui.colonne("Joueurs max", "nbMaxJoueur"));
        salons.getColumns().add(Ui.colonne("IA", "nbAi"));
        salons.getColumns().add(Ui.colonne("Statut", "status"));
        salons.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        salons.setPlaceholder(new Label("Aucune partie ouverte, créez-en une !"));
        VBox.setVgrow(salons, Priority.ALWAYS);

        Button rafraichir = new Button("Rafraîchir");
        rafraichir.setOnAction(e -> chargerSalons());
        Button rejoindre = new Button("Rejoindre la partie sélectionnée");
        // le bouton reste gris tant qu'aucune ligne n'est sélectionnée
        rejoindre.disableProperty().bind(salons.getSelectionModel().selectedItemProperty().isNull());
        rejoindre.setOnAction(e -> {
            long idSalon = salons.getSelectionModel().getSelectedItem().path("idSalon").asLong();
            Ui.executer(() -> api.joindreSalon(idSalon), this::entrerDansSalon, this::afficherErreur);
        });

        // Spinner(minimum, maximum, valeur de départ) : une partie a entre 3 et 6 joueurs
        Spinner<Integer> nbMax = new Spinner<>(3, 6, 4);
        Spinner<Integer> nbIA = new Spinner<>(0, 5, 1);
        Button creer = new Button("Créer une partie");
        creer.setOnAction(e -> {
            // +1 pour le joueur qui crée la partie
            if (nbIA.getValue() + 1 > nbMax.getValue()) {
                Ui.erreur(message, "Trop d'IA : il faut au moins une place pour vous");
                return;
            }
            Ui.executer(() -> api.creerSalon(nbMax.getValue(), nbIA.getValue()),
                    this::entrerDansSalon, this::afficherErreur);
        });

        HBox actions = new HBox(10, rafraichir, rejoindre);
        HBox creation = new HBox(10, new Label("Nouvelle partie :"), new Label("joueurs max"), nbMax,
                new Label("dont IA"), nbIA, creer);
        creation.setAlignment(Pos.CENTER_LEFT);
        VBox box = new VBox(10, salons, actions, new Separator(), creation);
        box.setPadding(new Insets(10));
        return box;
    }

    /** Ouvre l'écran de jeu. Le numéro de partie est vide tant que le salon n'est pas plein. */
    private void entrerDansSalon(JsonNode salon) {
        Long idGame = salon.path("idGame").isNumber() ? salon.path("idGame").asLong() : null;
        app.afficherPartie(salon.path("idSalon").asLong(), idGame);
    }

    /** Demande les salons ouverts au GameService. */
    private void chargerSalons() {
        Ui.executer(api::listerSalons, liste -> Ui.remplir(salons, liste), this::afficherErreur);
    }

    // ---------- Historique ----------

    /** Onglet Mon historique : les parties terminées, et le signalement d'un joueur. */
    private VBox ongletHistorique() {
        historique.getColumns().add(Ui.colonne("Partie", "idPartie"));
        historique.getColumns().add(Ui.colonne("Date de fin", "dateFin"));
        historique.getColumns().add(Ui.colonne("Score", "score"));
        historique.getColumns().add(Ui.colonne("Tuiles restantes", "tuilesRestantes"));
        historique.getColumns().add(Ui.colonne("Victoire", "vainqueur"));
        historique.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        historique.setPlaceholder(new Label("Aucune partie terminée pour le moment"));
        VBox.setVgrow(historique, Priority.ALWAYS);

        TextField idSignale = new TextField();
        idSignale.setPromptText("id du joueur");
        idSignale.setPrefWidth(110);
        TextField raison = new TextField();
        raison.setPromptText("raison");
        HBox.setHgrow(raison, Priority.ALWAYS);
        Button signaler = new Button("Signaler");
        // il faut d'abord choisir une partie dans le tableau
        signaler.disableProperty().bind(historique.getSelectionModel().selectedItemProperty().isNull());
        signaler.setOnAction(e -> {
            long idPartie = historique.getSelectionModel().getSelectedItem().path("idPartie").asLong();
            signalerJoueur(idSignale.getText(), idPartie, raison.getText());
        });
        HBox ligne = new HBox(10, new Label("Signaler un joueur de la partie sélectionnée :"),
                idSignale, raison, signaler);
        ligne.setAlignment(Pos.CENTER_LEFT);

        Button rafraichir = new Button("Rafraîchir");
        rafraichir.setOnAction(e -> chargerHistorique());
        VBox box = new VBox(10, historique, rafraichir, new Separator(), ligne);
        box.setPadding(new Insets(10));
        return box;
    }

    /** Demande l'historique du joueur au LadderService. */
    private void chargerHistorique() {
        Ui.executer(api::historique, liste -> Ui.remplir(historique, liste), e -> {
            // 404 = le joueur n'a encore fini aucune partie : ce n'est pas une vraie erreur
            if (e instanceof ApiException api404 && api404.getStatut() == 404) {
                historique.getItems().clear();
            } else {
                afficherErreur(e);
            }
        });
    }

    /** Vérifie la saisie, puis envoie le signalement au PlayerService. */
    private void signalerJoueur(String idTexte, long idPartie, String raison) {
        long idSignale;
        try {
            idSignale = Long.parseLong(idTexte.trim());
        } catch (NumberFormatException ex) {
            Ui.erreur(message, "L'id du joueur signalé doit être un nombre");
            return;
        }
        if (raison.isBlank()) {
            Ui.erreur(message, "Indiquez une raison");
            return;
        }
        Ui.executer(() -> {
                    api.signaler(idSignale, idPartie, raison.trim());
                    return null;
                },
                ok -> Ui.info(message, "Signalement envoyé"), this::afficherErreur);
    }

    // ---------- Classement ----------

    /** Onglet Classement : les joueurs et leurs victoires. */
    private VBox ongletClassement() {
        classement.getColumns().add(Ui.colonne("Joueur", "idJoueur"));
        classement.getColumns().add(Ui.colonne("Victoires", "nbVictoires"));
        classement.getColumns().add(Ui.colonne("Parties jouées", "nbPartieJouees"));
        classement.getColumns().add(Ui.colonne("Ratio", "ratioVictoires"));
        classement.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(classement, Priority.ALWAYS);
        Button rafraichir = new Button("Rafraîchir");
        rafraichir.setOnAction(e -> chargerClassement());
        VBox box = new VBox(10, classement, rafraichir);
        box.setPadding(new Insets(10));
        return box;
    }

    /** Demande le classement au LadderService (il est déjà trié par le service). */
    private void chargerClassement() {
        Ui.executer(api::classement, liste -> Ui.remplir(classement, liste), this::afficherErreur);
    }

    // ---------- Administration ----------

    /** Onglet Administration : les signalements, avec les boutons pour bannir ou réactiver. */
    private VBox ongletAdmin() {
        signalements.getColumns().add(Ui.colonne("Signalement", "idSignalement"));
        signalements.getColumns().add(Ui.colonne("Joueur signalé", "idJoueurSignale"));
        signalements.getColumns().add(Ui.colonne("Partie", "idPartie"));
        signalements.getColumns().add(Ui.colonne("Raison", "raison"));
        signalements.getColumns().add(Ui.colonne("Statut", "statut"));
        signalements.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(signalements, Priority.ALWAYS);

        Button bannir = new Button("Bannir le joueur signalé");
        Button reactiver = new Button("Réactiver le joueur");
        // les deux boutons restent gris tant qu'aucun signalement n'est sélectionné
        bannir.disableProperty().bind(signalements.getSelectionModel().selectedItemProperty().isNull());
        reactiver.disableProperty().bind(signalements.getSelectionModel().selectedItemProperty().isNull());
        bannir.setOnAction(e -> changerStatutSelection("BANNI"));
        reactiver.setOnAction(e -> changerStatutSelection("ACTIF"));
        Button rafraichir = new Button("Rafraîchir");
        rafraichir.setOnAction(e -> chargerSignalements());

        VBox box = new VBox(10, signalements, new HBox(10, rafraichir, bannir, reactiver));
        box.setPadding(new Insets(10));
        return box;
    }

    /** Bannit ou réactive le joueur du signalement sélectionné. */
    private void changerStatutSelection(String statut) {
        long idJoueur = signalements.getSelectionModel().getSelectedItem().path("idJoueurSignale").asLong();
        Ui.executer(() -> {
                    api.changerStatut(idJoueur, statut);
                    return null;
                },
                ok -> {
                    Ui.info(message, "Joueur " + idJoueur + " : " + statut);
                    chargerSignalements();
                },
                this::afficherErreur);
    }

    /** Demande la liste des signalements au PlayerService. */
    private void chargerSignalements() {
        Ui.executer(api::signalements, liste -> Ui.remplir(signalements, liste), this::afficherErreur);
    }

    // ---------- commun ----------

    /** Crée un onglet qu'on ne peut pas fermer. */
    private static Tab onglet(String titre, Parent contenu) {
        Tab tab = new Tab(titre, contenu);
        tab.setClosable(false);
        return tab;
    }

    /** Affiche une erreur en rouge en bas de l'écran. */
    private void afficherErreur(Exception e) {
        Ui.erreur(message, e.getMessage());
    }

    public Parent getRacine() {
        return racine;
    }
}