package fr.miage.skull.modele;

import jakarta.persistence.*;
import java.time.LocalDateTime;

// Tentative d'achat : le joueur doit résoudre le calcul
@Entity
@Table(name = "achat")
public class Achat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_apparence")
    private Apparence apparence;

    private Long idJoueur; // joueur du PlayerService (autre base)

    private String operation; // ex. "7 x 8"

    private int resultatAttendu; // jamais envoyé au client

    @Enumerated(EnumType.STRING)
    private StatutAchat statut;

    private LocalDateTime dateAchat;

    protected Achat() {
    }

    public Achat(Apparence apparence, Long idJoueur, String operation, int resultatAttendu) {
        this.apparence = apparence;
        this.idJoueur = idJoueur;
        this.operation = operation;
        this.resultatAttendu = resultatAttendu;
        this.statut = StatutAchat.EN_ATTENTE;
        this.dateAchat = LocalDateTime.now();
    }

    public boolean estTermine() { return statut != StatutAchat.EN_ATTENTE; }
    public void valider() { this.statut = StatutAchat.VALIDE; }
    public void echouer() { this.statut = StatutAchat.ECHOUE; }

    public Long getId() { return id; }
    public Apparence getApparence() { return apparence; }
    public Long getIdJoueur() { return idJoueur; }
    public String getOperation() { return operation; }
    public int getResultatAttendu() { return resultatAttendu; }
    public StatutAchat getStatut() { return statut; }
    public LocalDateTime getDateAchat() { return dateAchat; }
}
