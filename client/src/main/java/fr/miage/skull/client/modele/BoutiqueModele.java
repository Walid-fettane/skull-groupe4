package fr.miage.skull.client.modele;

import fr.miage.skull.client.dtos.AchatDto;
import fr.miage.skull.client.dtos.ApparenceDto;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.util.List;

public class BoutiqueModele {

    private final ObservableList<ApparenceDto> apparences = FXCollections.observableArrayList();
    private AchatDto achatEnCours;

    public ObservableList<ApparenceDto> getApparences() {
        return apparences;
    }

    public void setApparences(List<ApparenceDto> liste) {
        Platform.runLater(() -> apparences.setAll(liste));
    }

    public AchatDto getAchatEnCours() {
        return achatEnCours;
    }

    public void setAchatEnCours(AchatDto achat) {
        this.achatEnCours = achat;
    }
}
