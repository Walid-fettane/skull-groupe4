package fr.miage.skull.client.modele;

import fr.miage.skull.client.dtos.SignalementDto;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.util.List;

public class AdministrationModele {

    private final ObservableList<SignalementDto> signalements = FXCollections.observableArrayList();

    public ObservableList<SignalementDto> getSignalements() {
        return signalements;
    }

    public void setSignalements(List<SignalementDto> liste) {
        Platform.runLater(() -> signalements.setAll(liste));
    }
}
