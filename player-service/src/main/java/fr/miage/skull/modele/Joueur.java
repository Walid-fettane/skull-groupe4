package fr.miage.skull.modele;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "joueur")
public class Joueur {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String motDePasse; // haché avec BCrypt

    @Enumerated(EnumType.STRING)
    private Role role;

    @Enumerated(EnumType.STRING)
    private StatutJoueur statut;

    private LocalDate dateInscription;

    protected Joueur() {
    }

    public Joueur(String email, String motDePasse, Role role) {
        this.email = email;
        this.motDePasse = motDePasse;
        this.role = role;
        this.statut = StatutJoueur.ACTIF;
        this.dateInscription = LocalDate.now();
    }

    public boolean estBanni() { return statut == StatutJoueur.BANNI; }
    public void bannir() { this.statut = StatutJoueur.BANNI; }
    public void reactiver() { this.statut = StatutJoueur.ACTIF; }

    public Long getId() { return id; }
    public String getEmail() { return email; }
    public String getMotDePasse() { return motDePasse; }
    public Role getRole() { return role; }
    public StatutJoueur getStatut() { return statut; }
    public LocalDate getDateInscription() { return dateInscription; }
}
