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
        t.setDaemon(true);
        return t;
    });

    private Ui() {
    }

    /** Lance l'appel en arrière-plan puis revient sur le thread JavaFX avec le résultat ou l'erreur. */
    public static <T> void executer(Callable<T> appel, Consumer<T> succes, Consumer<Exception> erreur) {
        RESEAU.submit(() -> {
            try {
                T resultat = appel.call();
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

    public static void remplir(TableView<JsonNode> table, JsonNode liste) {
        table.getItems().clear();
        if (liste != null && liste.isArray()) {
            liste.forEach(table.getItems()::add);
        }
    }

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

    public static void erreur(Label label, String message) {
        label.setStyle("-fx-text-fill: #c0392b;");
        label.setText(message);
    }

    public static void info(Label label, String message) {
        label.setStyle("-fx-text-fill: #2e7d32;");
        label.setText(message);
    }
}