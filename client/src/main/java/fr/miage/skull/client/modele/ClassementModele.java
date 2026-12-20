package fr.miage.skull.client.modele;

import fr.miage.skull.client.dtos.JoueurStatsDto;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.util.List;

public class ClassementModele {

    private final ObservableList<JoueurStatsDto> classement = FXCollections.observableArrayList();

    public ObservableList<JoueurStatsDto> getClassement() {
        return classement;
    }

    public void setClassement(List<JoueurStatsDto> joueurs) {
        Platform.runLater(() -> classement.setAll(joueurs));
    }
}
