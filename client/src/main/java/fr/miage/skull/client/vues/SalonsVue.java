package fr.miage.skull.client.vues;

import fr.miage.skull.client.controleur.SalonsControleur;
import fr.miage.skull.client.dtos.SalonDto;
import fr.miage.skull.client.modele.SalonsModele;
import javafx.application.Platform;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

public class SalonsVue extends BorderPane {

    private SalonsControleur controleur;

    private final TableView<SalonDto> table = new TableView<>();
    private final Label message = new Label();

    public SalonsVue(SalonsModele modele) {
        TableColumn<SalonDto, Long> colSalon = new TableColumn<>("Salon");
        colSalon.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().idSalon()));
        TableColumn<SalonDto, Long> colCreateur = new TableColumn<>("Créateur");
        colCreateur.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().idCreateur()));
        TableColumn<SalonDto, Long> colJoueurs = new TableColumn<>("Joueurs max");
        colJoueurs.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().nbMaxJoueur()));
        TableColumn<SalonDto, Long> colIa = new TableColumn<>("IA");
        colIa.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().nbAi()));
        TableColumn<SalonDto, String> colStatut = new TableColumn<>("Statut");
        colStatut.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().status()));

        table.getColumns().add(colSalon);
        table.getColumns().add(colCreateur);
        table.getColumns().add(colJoueurs);
        table.getColumns().add(colIa);
        table.getColumns().add(colStatut);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("Aucune partie ouverte, créez-en une !"));
        table.setItems(modele.getSalons());
        VBox.setVgrow(table, Priority.ALWAYS);

        Button rafraichir = new Button("Rafraîchir");
        rafraichir.setOnAction(e -> controleur.charger());
        Button rejoindre = new Button("Rejoindre la partie sélectionnée");
        rejoindre.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        rejoindre.setOnAction(e -> controleur.rejoindre(table.getSelectionModel().getSelectedItem()));
        HBox actions = new HBox(10, rafraichir, rejoindre);

        Spinner<Integer> nbMax = new Spinner<>(3, 6, 4);
        nbMax.setPrefWidth(80);
        Spinner<Integer> nbIa = new Spinner<>(0, 5, 1);
        nbIa.setPrefWidth(80);
        Button creer = new Button("Créer une partie");
        creer.setOnAction(e -> controleur.creer(nbMax.getValue(), nbIa.getValue()));
        HBox creation = new HBox(10, new Label("Nouvelle partie :"), new Label("joueurs max"), nbMax,
                new Label("dont IA"), nbIa, creer);
        creation.setAlignment(Pos.CENTER_LEFT);

        VBox contenu = new VBox(10, table, actions, creation, message);
        contenu.setPadding(new Insets(10));
        setCenter(contenu);
    }

    public void setControleur(SalonsControleur controleur) {
        this.controleur = controleur;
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
}
