package fr.miage.skull.client.modele;

import fr.miage.skull.client.dtos.HistoriqueDto;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.util.List;

public class HistoriqueModele {

    private final ObservableList<HistoriqueDto> parties = FXCollections.observableArrayList();

    public ObservableList<HistoriqueDto> getParties() {
        return parties;
    }

    public void setParties(List<HistoriqueDto> liste) {
        Platform.runLater(() -> parties.setAll(liste));
    }
}
