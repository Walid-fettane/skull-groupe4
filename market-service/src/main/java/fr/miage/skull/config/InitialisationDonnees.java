package fr.miage.skull.config;

import fr.miage.skull.modele.Apparence;
import fr.miage.skull.modele.StatutApparence;
import fr.miage.skull.repository.ApparenceRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

// Catalogue créé au premier démarrage
@Configuration
public class InitialisationDonnees {

    @Bean
    public CommandLineRunner creerCatalogue(ApparenceRepository apparenceRepository) {
        return args -> {
            if (apparenceRepository.count() == 0) {
                apparenceRepository.saveAll(List.of(
                        new Apparence("Classique", "Skull", "fleur-classique.png", "crane-classique.png", StatutApparence.DISPONIBLE),
                        new Apparence("Dia de los Muertos", "Mexique", "fleur-mexique.png", "crane-mexique.png", StatutApparence.VERROUILLEE),
                        new Apparence("Samouraï", "Japon", "fleur-japon.png", "crane-japon.png", StatutApparence.VERROUILLEE),
                        new Apparence("Viking", "Scandinavie", "fleur-viking.png", "crane-viking.png", StatutApparence.VERROUILLEE)
                ));
            }
        };
    }
}
