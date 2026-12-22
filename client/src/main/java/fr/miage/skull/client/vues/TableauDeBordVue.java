package fr.miage.skull.client.vues;

import fr.miage.skull.client.controleur.TableauDeBordControleur;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;

public class TableauDeBordVue extends BorderPane {

    private TableauDeBordControleur controleur;

    private final Label utilisateur = new Label();
    private final TabPane onglets = new TabPane();

    public TableauDeBordVue() {
        Region espace = new Region();
        HBox.setHgrow(espace, Priority.ALWAYS);
        Button deconnexion = new Button("Déconnexion");
        deconnexion.setOnAction(e -> controleur.deconnecter());

        HBox entete = new HBox(10, utilisateur, espace, deconnexion);
        entete.setAlignment(Pos.CENTER_LEFT);
        entete.setPadding(new Insets(10));

        setTop(entete);
        setCenter(onglets);
    }

    public void setControleur(TableauDeBordControleur controleur) {
        this.controleur = controleur;
    }

    public void afficherUtilisateur(String texte) {
        Platform.runLater(() -> utilisateur.setText(texte));
    }

    public void ajouterOnglet(String titre, Node contenu) {
        Tab onglet = new Tab(titre, contenu);
        onglet.setClosable(false);
        onglets.getTabs().add(onglet);
    }
}
