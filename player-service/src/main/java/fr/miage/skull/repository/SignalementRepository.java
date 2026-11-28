package fr.miage.skull.repository;

import fr.miage.skull.modele.Signalement;
import fr.miage.skull.modele.StatutSignalement;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SignalementRepository extends JpaRepository<Signalement, Long> {
    List<Signalement> findByStatut(StatutSignalement statut);
    boolean existsBySignaleurIdAndSignaleIdAndIdPartie(Long idSignaleur, Long idSignale, Long idPartie);
}
