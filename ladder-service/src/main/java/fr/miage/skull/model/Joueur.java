package fr.miage.skull.model;

import jakarta.persistence.*;

@Entity
@Table(name="JOUEUR_STATS")
public class Joueur {
    @Id
    private Long idJoueur;

    private long nbVictoires;
    private long nbParties;

    public Joueur() {
    }

    public Joueur(Long idJoueur) {
        this.idJoueur = idJoueur;
    }

    public Long getIdJoueur() {
        return idJoueur;
    }

    public void setIdJoueur(Long idJoueur) {
        this.idJoueur = idJoueur;
    }


    public long getNbVictoires() {
        return nbVictoires;
    }

    public void setNbVictoires(long nbVictoires) {
        this.nbVictoires = nbVictoires;
    }

    public long getNbParties() {
        return nbParties;
    }

    public void setNbParties(long nbParties) {
        this.nbParties = nbParties;
    }
}