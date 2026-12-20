package fr.miage.skull.client.vues;

import fr.miage.skull.client.controleur.ClassementControleur;
import fr.miage.skull.client.dtos.JoueurStatsDto;
import fr.miage.skull.client.modele.ClassementModele;
import javafx.application.Platform;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

public class ClassementVue extends BorderPane {

    private ClassementControleur controleur;

    private final TableView<JoueurStatsDto> table = new TableView<>();
    private final Label message = new Label();

    public ClassementVue(ClassementModele modele) {
        TableColumn<JoueurStatsDto, Long> colJoueur = new TableColumn<>("Joueur");
        colJoueur.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().idJoueur()));
        TableColumn<JoueurStatsDto, Long> colVictoires = new TableColumn<>("Victoires");
        colVictoires.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().nbVictoires()));
        TableColumn<JoueurStatsDto, Long> colParties = new TableColumn<>("Parties jouées");
        colParties.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().nbPartieJouees()));
        TableColumn<JoueurStatsDto, String> colRatio = new TableColumn<>("Ratio");
        colRatio.setCellValueFactory(d -> new SimpleStringProperty(
                String.format("%.2f", d.getValue().ratioVictoires())));

        table.getColumns().add(colJoueur);
        table.getColumns().add(colVictoires);
        table.getColumns().add(colParties);
        table.getColumns().add(colRatio);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("Aucun joueur classé pour le moment"));
        table.setItems(modele.getClassement());
        VBox.setVgrow(table, Priority.ALWAYS);

        Button rafraichir = new Button("Rafraîchir");
        rafraichir.setOnAction(e -> controleur.charger());

        VBox contenu = new VBox(10, table, rafraichir, message);
        contenu.setPadding(new Insets(10));
        setCenter(contenu);
    }

    public void setControleur(ClassementControleur controleur) {
        this.controleur = controleur;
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
