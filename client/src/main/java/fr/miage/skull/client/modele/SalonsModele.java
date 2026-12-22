package fr.miage.skull.client.modele;

import fr.miage.skull.client.dtos.SalonDto;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.util.List;

public class SalonsModele {

    private final ObservableList<SalonDto> salons = FXCollections.observableArrayList();

    public ObservableList<SalonDto> getSalons() {
        return salons;
    }

    public void setSalons(List<SalonDto> liste) {
        Platform.runLater(() -> salons.setAll(liste));
    }
}
