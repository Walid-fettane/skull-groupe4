package fr.miage.skull.modele;

import jakarta.persistence.*;

// Set d'illustrations des tuiles (fleurs et crâne)
@Entity
@Table(name = "apparence")
public class Apparence {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String nom;

    private String culture;

    private String imageFleur;

    private String imageCrane;

    @Enumerated(EnumType.STRING)
    private StatutApparence statut;

    protected Apparence() {
    }

    public Apparence(String nom, String culture, String imageFleur, String imageCrane, StatutApparence statut) {
        this.nom = nom;
        this.culture = culture;
        this.imageFleur = imageFleur;
        this.imageCrane = imageCrane;
        this.statut = statut;
    }

    public boolean estDisponible() { return statut == StatutApparence.DISPONIBLE; }

    // disponible pour tous les joueurs après un achat réussi
    public void debloquer() { this.statut = StatutApparence.DISPONIBLE; }

    public Long getId() { return id; }
    public String getNom() { return nom; }
    public String getCulture() { return culture; }
    public String getImageFleur() { return imageFleur; }
    public String getImageCrane() { return imageCrane; }
    public StatutApparence getStatut() { return statut; }
}
