package fr.miage.skull;

import fr.miage.skull.dtos.ConnexionDTO;
import fr.miage.skull.dtos.InscriptionDTO;
import fr.miage.skull.dtos.JoueurDTO;
import fr.miage.skull.dtos.SignalementJoueurDTO;
import fr.miage.skull.exceptions.ActionImpossibleException;
import fr.miage.skull.exceptions.EmailDejaUtiliseException;
import fr.miage.skull.exceptions.JoueurIntrouvableException;
import fr.miage.skull.exceptions.SignalementDejaExistantException;
import fr.miage.skull.facade.PlayerFacadeImpl;
import fr.miage.skull.modele.Joueur;
import fr.miage.skull.modele.Role;
import fr.miage.skull.modele.Signalement;
import fr.miage.skull.modele.StatutJoueur;
import fr.miage.skull.modele.StatutSignalement;
import fr.miage.skull.repository.JoueurRepository;
import fr.miage.skull.repository.SignalementRepository;
import fr.miage.skull.security.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PlayerFacadeImplTest {

    @Mock JoueurRepository joueurRepository;
    @Mock SignalementRepository signalementRepository;
    @Mock PasswordEncoder passwordEncoder;
    @Mock AuthenticationManager authenticationManager;
    @Mock JwtService jwtService;

    @InjectMocks PlayerFacadeImpl facade;

    @Test
    void inscriptionRefuseeSiEmailDejaUtilise() {
        when(joueurRepository.existsByEmail("a@test.fr")).thenReturn(true);

        assertThrows(EmailDejaUtiliseException.class,
                () -> facade.inscrire(new InscriptionDTO("a@test.fr", "secret123")));
        verify(joueurRepository, never()).save(any());
    }

    @Test
    void impossibleDeSeSignalerSoiMeme() {
        SignalementJoueurDTO dto = new SignalementJoueurDTO(null, 5L, 10L, "triche", null);

        assertThrows(ActionImpossibleException.class, () -> facade.signaler(5L, dto));
        verify(signalementRepository, never()).save(any());
    }

    private Joueur joueur(String email) {
        return new Joueur(email, "hache", Role.JOUEUR);
    }

    @Test
    void inscriptionHacheLeMotDePasseEtCreeUnJoueurActif() {
        when(passwordEncoder.encode("secret123")).thenReturn("hache");
        when(joueurRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        JoueurDTO cree = facade.inscrire(new InscriptionDTO("a@test.fr", "secret123"));

        ArgumentCaptor<Joueur> enregistre = ArgumentCaptor.forClass(Joueur.class);
        verify(joueurRepository).save(enregistre.capture());
        assertEquals("hache", enregistre.getValue().getMotDePasse());
        assertEquals("a@test.fr", cree.email());
        assertEquals(Role.JOUEUR, cree.role());
        assertEquals(StatutJoueur.ACTIF, cree.statut());
    }

    @Test
    void connexionReussieRenvoieLeJeton() {
        when(joueurRepository.findByEmail("a@test.fr")).thenReturn(Optional.of(joueur("a@test.fr")));
        when(jwtService.generateToken("a@test.fr", null, List.of("ROLE_JOUEUR"))).thenReturn("jeton");

        assertEquals("jeton", facade.connecter(new ConnexionDTO("a@test.fr", "secret123")));
        verify(authenticationManager).authenticate(any());
    }

    @Test
    void connexionRefuseeSiMauvaisMotDePasse() {
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("faux"));

        assertThrows(BadCredentialsException.class,
                () -> facade.connecter(new ConnexionDTO("a@test.fr", "faux")));
        verifyNoInteractions(jwtService);
    }

    @Test
    void joueurInconnuIntrouvable() {
        when(joueurRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(JoueurIntrouvableException.class, () -> facade.getJoueur(99L));
    }

    @Test
    void signalementEnregistreEnAttente() {
        when(joueurRepository.findById(1L)).thenReturn(Optional.of(joueur("a@test.fr")));
        when(joueurRepository.findById(2L)).thenReturn(Optional.of(joueur("b@test.fr")));
        when(signalementRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        SignalementJoueurDTO cree = facade.signaler(1L, new SignalementJoueurDTO(null, 2L, 10L, "triche", null));

        assertEquals(StatutSignalement.EN_ATTENTE, cree.statut());
        assertEquals("triche", cree.raison());
        assertEquals(10L, cree.idPartie());
    }

    @Test
    void signalementEnDoubleRefuse() {
        when(joueurRepository.findById(1L)).thenReturn(Optional.of(joueur("a@test.fr")));
        when(joueurRepository.findById(2L)).thenReturn(Optional.of(joueur("b@test.fr")));
        when(signalementRepository.existsBySignaleurIdAndSignaleIdAndIdPartie(any(), any(), any())).thenReturn(true);
        SignalementJoueurDTO dto = new SignalementJoueurDTO(null, 2L, 10L, "triche", null);

        assertThrows(SignalementDejaExistantException.class, () -> facade.signaler(1L, dto));
        verify(signalementRepository, never()).save(any());
    }

    @Test
    void impossibleDeSignalerUnJoueurInconnu() {
        when(joueurRepository.findById(1L)).thenReturn(Optional.of(joueur("a@test.fr")));
        when(joueurRepository.findById(99L)).thenReturn(Optional.empty());
        SignalementJoueurDTO dto = new SignalementJoueurDTO(null, 99L, 10L, "triche", null);

        assertThrows(JoueurIntrouvableException.class, () -> facade.signaler(1L, dto));
        verify(signalementRepository, never()).save(any());
    }

    @Test
    void bannirUnJoueurTraiteSesSignalements() {
        Joueur signale = joueur("b@test.fr");
        Signalement signalement = new Signalement(joueur("a@test.fr"), signale, 10L, "triche");
        when(joueurRepository.findById(2L)).thenReturn(Optional.of(signale));
        when(joueurRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(signalementRepository.findBySignaleIdAndStatut(2L, StatutSignalement.EN_ATTENTE))
                .thenReturn(List.of(signalement));

        JoueurDTO banni = facade.changerStatut(2L, StatutJoueur.BANNI);

        assertEquals(StatutJoueur.BANNI, banni.statut());
        assertEquals(StatutSignalement.TRAITE, signalement.getStatut());
    }

    @Test
    void impossibleDeBannirUnAdministrateur() {
        Joueur admin = new Joueur("admin@test.fr", "hache", Role.ADMIN);
        when(joueurRepository.findById(1L)).thenReturn(Optional.of(admin));

        assertThrows(ActionImpossibleException.class, () -> facade.changerStatut(1L, StatutJoueur.BANNI));
        assertEquals(StatutJoueur.ACTIF, admin.getStatut());
        verify(joueurRepository, never()).save(any());
    }

    @Test
    void reactiverUnJoueurBanni() {
        Joueur banni = joueur("b@test.fr");
        banni.bannir();
        when(joueurRepository.findById(2L)).thenReturn(Optional.of(banni));
        when(joueurRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        assertEquals(StatutJoueur.ACTIF, facade.changerStatut(2L, StatutJoueur.ACTIF).statut());
        verifyNoInteractions(signalementRepository);
    }

    @Test
    void signalementsSansFiltreRenvoieTout() {
        when(signalementRepository.findAll()).thenReturn(List.of(
                new Signalement(joueur("a@test.fr"), joueur("b@test.fr"), 10L, "triche"),
                new Signalement(joueur("c@test.fr"), joueur("b@test.fr"), 11L, "insultes")));

        assertEquals(2, facade.getSignalements(null).size());
        verify(signalementRepository, never()).findByStatut(any());
    }

    @Test
    void signalementsFiltresParStatut() {
        when(signalementRepository.findByStatut(StatutSignalement.EN_ATTENTE)).thenReturn(List.of(
                new Signalement(joueur("a@test.fr"), joueur("b@test.fr"), 10L, "triche")));

        assertEquals(1, facade.getSignalements(StatutSignalement.EN_ATTENTE).size());
        verify(signalementRepository, never()).findAll();
    }
}
