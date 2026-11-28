package fr.miage.skull.modele;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "signalement")
public class Signalement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_signaleur")
    private Joueur signaleur;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_signale")
    private Joueur signale;

    private Long idPartie; // référence vers le GameService, pas une clé étrangère

    private String raison;

    private LocalDateTime dateSignalement;

    @Enumerated(EnumType.STRING)
    private StatutSignalement statut;

    protected Signalement() {
    }

    public Signalement(Joueur signaleur, Joueur signale, Long idPartie, String raison) {
        this.signaleur = signaleur;
        this.signale = signale;
        this.idPartie = idPartie;
        this.raison = raison;
        this.dateSignalement = LocalDateTime.now();
        this.statut = StatutSignalement.EN_ATTENTE;
    }

    public void marquerTraite() { this.statut = StatutSignalement.TRAITE; }

    public Long getId() { return id; }
    public Joueur getSignaleur() { return signaleur; }
    public Joueur getSignale() { return signale; }
    public Long getIdPartie() { return idPartie; }
    public String getRaison() { return raison; }
    public LocalDateTime getDateSignalement() { return dateSignalement; }
    public StatutSignalement getStatut() { return statut; }
}
