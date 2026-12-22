package fr.miage.skull.client.vues;

import fr.miage.skull.client.controleur.AdministrationControleur;
import fr.miage.skull.client.dtos.SignalementDto;
import fr.miage.skull.client.modele.AdministrationModele;
import javafx.application.Platform;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

public class AdministrationVue extends BorderPane {

    private AdministrationControleur controleur;

    private final TableView<SignalementDto> table = new TableView<>();
    private final Label message = new Label();

    public AdministrationVue(AdministrationModele modele) {
        TableColumn<SignalementDto, Long> colSignalement = new TableColumn<>("Signalement");
        colSignalement.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().idSignalement()));
        TableColumn<SignalementDto, Long> colJoueur = new TableColumn<>("Joueur signalé");
        colJoueur.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().idJoueurSignale()));
        TableColumn<SignalementDto, Long> colPartie = new TableColumn<>("Partie");
        colPartie.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().idPartie()));
        TableColumn<SignalementDto, String> colRaison = new TableColumn<>("Raison");
        colRaison.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().raison()));
        TableColumn<SignalementDto, String> colStatut = new TableColumn<>("Statut");
        colStatut.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().statut()));

        table.getColumns().add(colSignalement);
        table.getColumns().add(colJoueur);
        table.getColumns().add(colPartie);
        table.getColumns().add(colRaison);
        table.getColumns().add(colStatut);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("Aucun signalement pour le moment"));
        table.setItems(modele.getSignalements());
        VBox.setVgrow(table, Priority.ALWAYS);

        Button rafraichir = new Button("Rafraîchir");
        rafraichir.setOnAction(e -> controleur.charger());
        Button bannir = new Button("Bannir le joueur signalé");
        bannir.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        bannir.setOnAction(e -> controleur.bannir(joueurSelectionne()));
        Button reactiver = new Button("Réactiver le joueur");
        reactiver.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        reactiver.setOnAction(e -> controleur.reactiver(joueurSelectionne()));

        VBox contenu = new VBox(10, table, new HBox(10, rafraichir, bannir, reactiver), message);
        contenu.setPadding(new Insets(10));
        setCenter(contenu);
    }

    public void setControleur(AdministrationControleur controleur) {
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

    private long joueurSelectionne() {
        return table.getSelectionModel().getSelectedItem().idJoueurSignale();
    }
}
