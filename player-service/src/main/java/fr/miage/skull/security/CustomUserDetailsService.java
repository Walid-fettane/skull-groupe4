package fr.miage.skull.security;

import fr.miage.skull.modele.Joueur;
import fr.miage.skull.repository.JoueurRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final JoueurRepository joueurRepository;

    public CustomUserDetailsService(JoueurRepository joueurRepository) {
        this.joueurRepository = joueurRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        Joueur joueur = joueurRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("Joueur non trouvé : " + email));
        // disabled = banni : Spring refuse alors la connexion
        return User.withUsername(joueur.getEmail())
                .password(joueur.getMotDePasse())
                .roles(joueur.getRole().name())
                .disabled(joueur.estBanni())
                .build();
    }
}
