package fr.miage.skull.client.vue;

import com.fasterxml.jackson.databind.JsonNode;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/** Petits outils partagés par les vues. */
public final class Ui {

    /** Les appels HTTP se font hors du thread JavaFX pour ne pas figer la fenêtre. */
    private static final ExecutorService RESEAU = Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r, "skull-reseau");
        t.setDaemon(true); // le thread s'arrête tout seul quand on ferme l'appli
        return t;
    });

    // classe d'outils : on ne crée jamais d'objet Ui
    private Ui() {
    }

    /** Lance l'appel en arrière-plan puis revient sur le thread JavaFX avec le résultat ou l'erreur. */
    public static <T> void executer(Callable<T> appel, Consumer<T> succes, Consumer<Exception> erreur) {
        RESEAU.submit(() -> {
            try {
                T resultat = appel.call();
                // seul le thread JavaFX a le droit de modifier l'écran : on lui renvoie le résultat
                Platform.runLater(() -> succes.accept(resultat));
            } catch (Exception e) {
                Platform.runLater(() -> erreur.accept(e));
            }
        });
    }

    /** Colonne de tableau qui affiche un champ d'un objet JSON. */
    public static TableColumn<JsonNode, String> colonne(String titre, String champ) {
        TableColumn<JsonNode, String> col = new TableColumn<>(titre);
        col.setCellValueFactory(c -> new SimpleStringProperty(texte(c.getValue().path(champ))));
        return col;
    }

    /** Remplit un tableau avec une liste JSON reçue d'un service. */
    public static void remplir(TableView<JsonNode> table, JsonNode liste) {
        table.getItems().clear();
        if (liste != null && liste.isArray()) {
            liste.forEach(table.getItems()::add);
        }
    }

    /** Transforme une valeur JSON en texte lisible (oui/non, 2 décimales...). */
    public static String texte(JsonNode noeud) {
        if (noeud == null || noeud.isMissingNode() || noeud.isNull()) {
            return "";
        }
        if (noeud.isBoolean()) {
            return noeud.asBoolean() ? "oui" : "non";
        }
        if (noeud.isDouble() || noeud.isFloat()) {
            return String.format("%.2f", noeud.asDouble());
        }
        return noeud.asText();
    }

    /** Affiche un message d'erreur. La couleur vient de style.css. */
    public static void erreur(Label label, String message) {
        label.setStyle("-fx-text-fill: -couleur-erreur;");
        label.setText(message);
    }

    /** Affiche un message d'information. La couleur vient de style.css. */
    public static void info(Label label, String message) {
        label.setStyle("-fx-text-fill: -couleur-info;");
        label.setText(message);
    }
}