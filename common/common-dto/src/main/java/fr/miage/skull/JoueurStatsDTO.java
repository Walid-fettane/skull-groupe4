package fr.miage.skull;

public class JoueurStatsDTO {
    private long idJoueur;
    private long nbVictoires;
    private long nbPartieJouees;
    private double ratioVictoires;

    public JoueurStatsDTO(Long idj , long nbVictoires, long nbPartieJouees) {
        this.idJoueur = idj;
        this.nbVictoires = nbVictoires;
        this.nbPartieJouees = nbPartieJouees;
        this.ratioVictoires = nbPartieJouees > 0 ? (double) nbVictoires / nbPartieJouees : 0.0;
    }

    public long getIdJoueur() {
        return idJoueur;
    }

    public long getNbVictoires() {
        return nbVictoires;
    }

    public long getNbPartieJouees() {
        return nbPartieJouees;
    }


    public double getRatioVictoires() {
        return ratioVictoires;
    }

}
