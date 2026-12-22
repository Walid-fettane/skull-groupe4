package fr.miage.skull.client.vues;

import fr.miage.skull.client.controleur.HistoriqueControleur;
import fr.miage.skull.client.dtos.HistoriqueDto;
import fr.miage.skull.client.modele.HistoriqueModele;
import javafx.application.Platform;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.time.format.DateTimeFormatter;

public class HistoriqueVue extends BorderPane {

    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private HistoriqueControleur controleur;

    private final TableView<HistoriqueDto> table = new TableView<>();
    private final Label message = new Label();

    public HistoriqueVue(HistoriqueModele modele) {
        TableColumn<HistoriqueDto, Long> colPartie = new TableColumn<>("Partie");
        colPartie.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().idPartie()));
        TableColumn<HistoriqueDto, String> colDate = new TableColumn<>("Date de fin");
        colDate.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().dateFin() == null ? "" : d.getValue().dateFin().format(FORMAT_DATE)));
        TableColumn<HistoriqueDto, Integer> colScore = new TableColumn<>("Score");
        colScore.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().score()));
        TableColumn<HistoriqueDto, Integer> colTuiles = new TableColumn<>("Tuiles restantes");
        colTuiles.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().tuilesRestantes()));
        TableColumn<HistoriqueDto, String> colVictoire = new TableColumn<>("Victoire");
        colVictoire.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().vainqueur() ? "oui" : "non"));

        table.getColumns().add(colPartie);
        table.getColumns().add(colDate);
        table.getColumns().add(colScore);
        table.getColumns().add(colTuiles);
        table.getColumns().add(colVictoire);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("Aucune partie terminée pour le moment"));
        table.setItems(modele.getParties());
        VBox.setVgrow(table, Priority.ALWAYS);

        Button rafraichir = new Button("Rafraîchir");
        rafraichir.setOnAction(e -> controleur.charger());

        TextField idSignale = new TextField();
        idSignale.setPromptText("id du joueur");
        idSignale.setPrefWidth(110);
        TextField raison = new TextField();
        raison.setPromptText("raison");
        HBox.setHgrow(raison, Priority.ALWAYS);
        Button signaler = new Button("Signaler");
        signaler.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        signaler.setOnAction(e -> controleur.signaler(
                table.getSelectionModel().getSelectedItem(), idSignale.getText(), raison.getText()));
        HBox signalement = new HBox(10, new Label("Signaler un joueur de la partie sélectionnée :"),
                idSignale, raison, signaler);
        signalement.setAlignment(Pos.CENTER_LEFT);

        VBox contenu = new VBox(10, table, rafraichir, signalement, message);
        contenu.setPadding(new Insets(10));
        setCenter(contenu);
    }

    public void setControleur(HistoriqueControleur controleur) {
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
