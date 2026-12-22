package fr.miage.skull.facade;

import fr.miage.skull.dtos.*;
import fr.miage.skull.exceptions.*;
import fr.miage.skull.modele.*;
import fr.miage.skull.repository.JoueurRepository;
import fr.miage.skull.repository.SignalementRepository;
import fr.miage.skull.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class PlayerFacadeImpl implements PlayerFacade {

    private final JoueurRepository joueurRepository;
    private final SignalementRepository signalementRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public PlayerFacadeImpl(JoueurRepository joueurRepository,
                            SignalementRepository signalementRepository,
                            PasswordEncoder passwordEncoder,
                            AuthenticationManager authenticationManager,
                            JwtService jwtService) {
        this.joueurRepository = joueurRepository;
        this.signalementRepository = signalementRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    @Override
    public JoueurDTO inscrire(InscriptionDTO dto) {
        if (joueurRepository.existsByEmail(dto.email())) {
            throw new EmailDejaUtiliseException(dto.email());
        }
        Joueur joueur = new Joueur(dto.email(), passwordEncoder.encode(dto.motDePasse()), Role.JOUEUR);
        return toDto(joueurRepository.save(joueur));
    }

    @Override
    public String connecter(ConnexionDTO dto) {
        // lève BadCredentialsException (401) ou DisabledException si le joueur est banni (403)
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(dto.email(), dto.motDePasse()));
        Joueur joueur = joueurRepository.findByEmail(dto.email())
                .orElseThrow(() -> new JoueurIntrouvableException(dto.email()));
        return jwtService.generateToken(joueur.getEmail(), joueur.getId(),
                List.of("ROLE_" + joueur.getRole().name()));
    }

    @Override
    @Transactional(readOnly = true)
    public JoueurDTO getJoueur(long idJoueur) {
        return toDto(trouverJoueur(idJoueur));
    }

    @Override
    @Transactional(readOnly = true)
    public JoueurDTO getJoueurParEmail(String email) {
        return joueurRepository.findByEmail(email)
                .map(this::toDto)
                .orElseThrow(() -> new JoueurIntrouvableException(email));
    }

    @Override
    public SignalementJoueurDTO signaler(long idSignaleur, SignalementJoueurDTO dto) {
        if (dto.idJoueurSignale() == idSignaleur) {
            throw new ActionImpossibleException("Impossible de se signaler soi-même");
        }
        Joueur signaleur = trouverJoueur(idSignaleur);
        Joueur signale = trouverJoueur(dto.idJoueurSignale());
        if (signalementRepository.existsBySignaleurIdAndSignaleIdAndIdPartie(
                signaleur.getId(), signale.getId(), dto.idPartie())) {
            throw new SignalementDejaExistantException();
        }
        Signalement signalement = new Signalement(signaleur, signale, dto.idPartie(), dto.raison());
        return toDto(signalementRepository.save(signalement));
    }

    @Override
    @Transactional(readOnly = true)
    public List<SignalementJoueurDTO> getSignalements(StatutSignalement statut) {
        List<Signalement> signalements = (statut == null)
                ? signalementRepository.findAll()
                : signalementRepository.findByStatut(statut);
        return signalements.stream().map(this::toDto).toList();
    }

    @Override
    public JoueurDTO changerStatut(long idJoueur, StatutJoueur statut) {
        Joueur joueur = trouverJoueur(idJoueur);
        if (statut == StatutJoueur.BANNI) {
            if (joueur.getRole() == Role.ADMIN) {
                throw new ActionImpossibleException("Impossible de bannir un administrateur");
            }
            joueur.bannir();
            signalementRepository.findBySignaleIdAndStatut(idJoueur, StatutSignalement.EN_ATTENTE)
                    .forEach(Signalement::marquerTraite);
        } else {
            joueur.reactiver();
        }
        return toDto(joueurRepository.save(joueur));
    }

    private Joueur trouverJoueur(long idJoueur) {
        return joueurRepository.findById(idJoueur)
                .orElseThrow(() -> new JoueurIntrouvableException(idJoueur));
    }

    private JoueurDTO toDto(Joueur j) {
        return new JoueurDTO(j.getId(), j.getEmail(), j.getRole(), j.getStatut(), j.getDateInscription());
    }

    private SignalementJoueurDTO toDto(Signalement s) {
        return new SignalementJoueurDTO(s.getId(), s.getSignale().getId(), s.getIdPartie(),
                s.getRaison(), s.getStatut());
    }
}
