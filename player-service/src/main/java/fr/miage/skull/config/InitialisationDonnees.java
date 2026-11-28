package fr.miage.skull.config;

import fr.miage.skull.modele.Joueur;
import fr.miage.skull.modele.Role;
import fr.miage.skull.repository.JoueurRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

// Le sujet : le compte administrateur est créé au premier démarrage
@Configuration
public class InitialisationDonnees {

    @Bean
    public CommandLineRunner creerAdmin(JoueurRepository joueurRepository,
                                        PasswordEncoder passwordEncoder,
                                        @Value("${skull.admin.email}") String email,
                                        @Value("${skull.admin.mot-de-passe}") String motDePasse) {
        return args -> {
            if (!joueurRepository.existsByEmail(email)) {
                joueurRepository.save(new Joueur(email, passwordEncoder.encode(motDePasse), Role.ADMIN));
            }
        };
    }
}
