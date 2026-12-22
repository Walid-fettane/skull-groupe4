package fr.miage.skull.client.modele;

import fr.miage.skull.client.dtos.GameStateDto;
import fr.miage.skull.client.dtos.PlayerGameDto;
import fr.miage.skull.client.dtos.SalonDto;
import javafx.application.Platform;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

public class PartieModele {

    private final PropertyChangeSupport support = new PropertyChangeSupport(this);
    private final long idSalon;
    private final long idJoueur;
    private Long idGame;
    private SalonDto salon;
    private GameStateDto etat;
    private boolean exclu;

    public PartieModele(SalonDto salon, long idJoueur) {
        this.idSalon = salon.idSalon();
        this.idGame = salon.idGame();
        this.salon = salon;
        this.idJoueur = idJoueur;
    }

    public void addPropertyChangeListener(PropertyChangeListener listener) {
        support.addPropertyChangeListener(listener);
    }

    public long getIdSalon() {
        return idSalon;
    }

    public long getIdJoueur() {
        return idJoueur;
    }

    public Long getIdGame() {
        return idGame;
    }

    public SalonDto getSalon() {
        return salon;
    }

    public GameStateDto getEtat() {
        return etat;
    }

    public void setSalon(SalonDto nouveau) {
        Platform.runLater(() -> {
            SalonDto ancien = salon;
            salon = nouveau;
            idGame = nouveau.idGame();
            support.firePropertyChange("salon", ancien, nouveau);
        });
    }

    public void setEtat(GameStateDto nouveau) {
        Platform.runLater(() -> {
            GameStateDto ancien = etat;
            etat = nouveau;
            support.firePropertyChange("etat", ancien, nouveau);
        });
    }

    public void exclure() {
        Platform.runLater(() -> {
            boolean ancien = exclu;
            exclu = true;
            support.firePropertyChange("exclu", ancien, true);
        });
    }

    public boolean estExclu() {
        return exclu;
    }

    public boolean estTerminee() {
        return etat != null && "TERMINE".equals(etat.status());
    }

    public boolean estMonTour() {
        return !exclu && etat != null && "EN_COURS".equals(etat.status()) && etat.idJoueurCourant() == idJoueur;
    }

    public String nomJoueur(long id) {
        if (id == idJoueur) {
            return "vous";
        }
        for (PlayerGameDto joueur : etat.playerGames()) {
            if (joueur.playerId() == id) {
                return joueur.username();
            }
        }
        return "joueur " + id;
    }
}
