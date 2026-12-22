package fr.miage.skull.client.vues;

import fr.miage.skull.client.controleur.BoutiqueControleur;
import fr.miage.skull.client.dtos.ApparenceDto;
import fr.miage.skull.client.modele.BoutiqueModele;
import javafx.application.Platform;
import javafx.collections.ListChangeListener;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;

public class BoutiqueVue extends BorderPane {

    private BoutiqueControleur controleur;

    private final FlowPane cartes = new FlowPane(12, 12);
    private final Label calcul = new Label();
    private final TextField reponse = new TextField();
    private final HBox zoneCalcul = new HBox(10);
    private final Label message = new Label();

    public BoutiqueVue(BoutiqueModele modele) {
        cartes.setPadding(new Insets(10));
        ScrollPane centre = new ScrollPane(cartes);
        centre.setFitToWidth(true);
        VBox.setVgrow(centre, Priority.ALWAYS);

        Button valider = new Button("Valider");
        valider.setOnAction(e -> controleur.valider(reponse.getText()));
        reponse.setOnAction(e -> controleur.valider(reponse.getText()));
        reponse.setPromptText("résultat");
        reponse.setPrefWidth(90);
        calcul.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
        zoneCalcul.getChildren().addAll(calcul, reponse, valider);
        zoneCalcul.setAlignment(Pos.CENTER_LEFT);
        zoneCalcul.setVisible(false);

        Button rafraichir = new Button("Rafraîchir");
        rafraichir.setOnAction(e -> controleur.charger());

        VBox contenu = new VBox(10, centre, zoneCalcul, message, rafraichir);
        contenu.setPadding(new Insets(10));
        setCenter(contenu);

        modele.getApparences().addListener((ListChangeListener<ApparenceDto>) c ->
                afficherApparences(modele.getApparences()));
    }

    public void setControleur(BoutiqueControleur controleur) {
        this.controleur = controleur;
    }

    public void afficherCalcul(String operation) {
        Platform.runLater(() -> {
            calcul.setText(operation + " = ?");
            reponse.clear();
            zoneCalcul.setVisible(true);
            reponse.requestFocus();
        });
    }

    public void cacherCalcul() {
        Platform.runLater(() -> zoneCalcul.setVisible(false));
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

    private void afficherApparences(List<ApparenceDto> apparences) {
        cartes.getChildren().clear();
        for (ApparenceDto apparence : apparences) {
            cartes.getChildren().add(carte(apparence));
        }
    }

    private VBox carte(ApparenceDto apparence) {
        Label nom = new Label(apparence.nom());
        nom.setStyle("-fx-font-size: 14px; -fx-font-weight: bold;");
        Label culture = new Label(apparence.culture());
        HBox images = new HBox(8, image(apparence.imageFleur()), image(apparence.imageCrane()));

        VBox carte = new VBox(6, nom, culture, images);
        if ("DISPONIBLE".equals(apparence.statut())) {
            Label disponible = new Label("Disponible");
            disponible.setStyle("-fx-text-fill: -couleur-info;");
            carte.getChildren().add(disponible);
        } else {
            Button acheter = new Button("Acheter");
            acheter.setOnAction(e -> controleur.acheter(apparence.idApparence()));
            carte.getChildren().add(acheter);
        }
        carte.setPadding(new Insets(10));
        carte.setStyle("-fx-border-color: #bbbbbb; -fx-border-radius: 6;"
                + " -fx-background-radius: 6; -fx-background-color: white;");
        return carte;
    }

    private ImageView image(String nomFichier) {
        return new ImageView(new Image(controleur.urlImage(nomFichier), 90, 90, true, true, true));
    }
}
