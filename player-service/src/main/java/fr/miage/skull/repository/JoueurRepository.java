package fr.miage.skull.repository;

import fr.miage.skull.modele.Joueur;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface JoueurRepository extends JpaRepository<Joueur, Long> {
    Optional<Joueur> findByEmail(String email);
    boolean existsByEmail(String email);
}
