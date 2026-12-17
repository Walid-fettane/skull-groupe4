package fr.miage.skull.repository;

import fr.miage.skull.modele.Apparence;
import fr.miage.skull.modele.StatutApparence;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ApparenceRepository extends JpaRepository<Apparence, Long> {
    List<Apparence> findByStatut(StatutApparence statut);
}
