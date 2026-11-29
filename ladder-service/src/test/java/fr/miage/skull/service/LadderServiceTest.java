package fr.miage.skull.service;


import fr.miage.skull.FinPartieDTO;
import fr.miage.skull.HistoriqueDTO;
import fr.miage.skull.JoueurStatsDTO;
import fr.miage.skull.PartieDetailDTO;
import fr.miage.skull.ParticipantDTO;
import fr.miage.skull.model.Joueur;
import fr.miage.skull.model.Participation;
import fr.miage.skull.model.Partie;
import fr.miage.skull.model.repository.JoueurRepository;
import fr.miage.skull.model.repository.ParticipationRepository;
import fr.miage.skull.model.repository.PartieRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class LadderServiceTest {

    @Mock private JoueurRepository joueurRepository;
    @Mock private PartieRepository partieRepository;
    @Mock private ParticipationRepository participationRepository;

    @InjectMocks private LadderService ladderService;


    private Joueur unJoueur(long id) {
        Joueur j = new Joueur();
        j.setIdJoueur(id);
        j.setNbParties(0);
        j.setNbVictoires(0);
        return j;
    }

    private FinPartieDTO uneFinDePartie(long gameServiceId, List<ParticipantDTO> participants) {
        return new FinPartieDTO(gameServiceId, 1L, participants);
    }

    private ParticipantDTO participant(long id, int score, int tuiles, boolean vainqueur) {
        return new ParticipantDTO(id, score, tuiles, vainqueur);
    }
    @BeforeEach
    void setUp() {
        lenient().when(joueurRepository.save(any(Joueur.class)))
                .thenAnswer(inv -> inv.getArgument(0));
    }


    @Test
    void getLeaderboardTrieParRatioDeVictoires() {
        Joueur j1 = unJoueur(1L); j1.setNbVictoires(10); j1.setNbParties(20);  // 0.50
        Joueur j2 = unJoueur(2L); j2.setNbVictoires(5);  j2.setNbParties(6);   // 0.83
        Joueur j3 = unJoueur(3L);                                              // 0 partie
        when(joueurRepository.findAll()).thenReturn(List.of(j1, j3, j2));

        List<JoueurStatsDTO> res = ladderService.getLeaderboard();

        assertThat(res).extracting(JoueurStatsDTO::getIdJoueur).containsExactly(2L, 1L, 3L);
        assertThat(res.get(0).getRatioVictoires()).isEqualTo(5.0 / 6);
    }

    @Test
    void getLeaderboardRetourneListeVideSiAucunJoueur() {
        when(joueurRepository.findAll()).thenReturn(List.of());

        assertThat(ladderService.getLeaderboard()).isEmpty();
    }

    @Test
    void getHistoriqueByJoueurRetourneEmptySiJoueurInconnu() {
        when(joueurRepository.existsById(99L)).thenReturn(false);

        assertThat(ladderService.getHistoriqueByJoueur(99L)).isEmpty();
        verifyNoInteractions(participationRepository);
    }

    @Test
    void getHistoriqueByJoueurMappeLesParticipationsEnDTO() {
        when(joueurRepository.existsById(1L)).thenReturn(true);

        Partie partie = new Partie();
        partie.setIdPartie(42L);
        partie.setDateFin(LocalDateTime.of(2026, 1, 1, 12, 0));

        Participation p = new Participation();
        p.setPartie(partie);
        p.setScore(100);
        p.setTuilesRestantes(2);
        p.setVainqueur(true);

        when(participationRepository.findByJoueur_IdJoueurOrderByPartie_DateFinDesc(1L))
                .thenReturn(List.of(p));

        Optional<List<HistoriqueDTO>> res = ladderService.getHistoriqueByJoueur(1L);

        assertThat(res).isPresent();
        assertThat(res.get()).hasSize(1);
        assertThat(res.get().get(0).idPartie()).isEqualTo(42L);
        assertThat(res.get().get(0).score()).isEqualTo(100);
        assertThat(res.get().get(0).vainqueur()).isTrue();
    }

    @Test
    void getHistoriqueByPartieRetourneEmptySiPartieInconnue() {
        when(partieRepository.findById(99L)).thenReturn(Optional.empty());

        assertThat(ladderService.getHistoriqueByPartie(99L)).isEmpty();
    }

    @Test
    void getHistoriqueByPartieMappeLesParticipations() {
        Partie partie = new Partie();
        partie.setIdPartie(42L);
        partie.setDateFin(LocalDateTime.of(2026, 1, 1, 12, 0));

        Joueur j = unJoueur(1L);
        Participation p = new Participation();
        p.setPartie(partie); p.setJoueur(j);
        p.setScore(100); p.setTuilesRestantes(2); p.setVainqueur(true);
        partie.getParticipations().add(p);

        when(partieRepository.findById(42L)).thenReturn(Optional.of(partie));

        Optional<PartieDetailDTO> res = ladderService.getHistoriqueByPartie(42L);

        assertThat(res).isPresent();
        assertThat(res.get().idPartie()).isEqualTo(42L);
        assertThat(res.get().participants()).hasSize(1);
        assertThat(res.get().participants().get(0).idJoueur()).isEqualTo(1L);
        assertThat(res.get().participants().get(0).vainqueur()).isTrue();
    }

    @Test
    void enregistrerRefuseSiJoueurEnDouble() {
        FinPartieDTO dto = uneFinDePartie(100L, List.of(
                participant(1, 100, 2, true),
                participant(1, 50, 0, false)));

        assertThatExceptionOfType(IllegalArgumentException.class)
                .isThrownBy(() -> ladderService.enregistrerFinPartie(dto))
                .withMessageContaining("plusieurs fois");

        verifyNoInteractions(joueurRepository, partieRepository);
    }

    @Test
    void enregistrerRefuseSiVainqueurAElimine() {
        FinPartieDTO dto = uneFinDePartie(100L, List.of(
                participant(1, 100, 0, true),
                participant(2, 50, 0, false)));

        assertThatExceptionOfType(IllegalArgumentException.class)
                .isThrownBy(() -> ladderService.enregistrerFinPartie(dto))
                .withMessageContaining("éliminé");

        verifyNoInteractions(joueurRepository, partieRepository);
    }

    @Test
    void enregistrerRefuseSiPlusieursVainqueurs() {
        FinPartieDTO dto = uneFinDePartie(100L, List.of(
                participant(1, 100, 2, true),
                participant(2, 50, 1, true)));

        assertThatExceptionOfType(IllegalArgumentException.class)
                .isThrownBy(() -> ladderService.enregistrerFinPartie(dto))
                .withMessageContaining("seul vainqueur");

        verifyNoInteractions(joueurRepository, partieRepository);
    }

    @Test
    void enregistrerRefuseSiPartieDejaEnregistree() {
        FinPartieDTO dto = uneFinDePartie(100L, List.of(participant(1, 100, 2, true)));
        when(partieRepository.existsByGameServiceId(100L)).thenReturn(true);

        assertThatExceptionOfType(IllegalStateException.class)
                .isThrownBy(() -> ladderService.enregistrerFinPartie(dto))
                .withMessageContaining("déjà été enregistrée");

        verify(partieRepository, never()).save(any());
    }

    @Test
    void enregistrerIncrementeNbPartiesEtNbVictoires() {
        when(partieRepository.existsByGameServiceId(100L)).thenReturn(false);
        Joueur j1 = unJoueur(1L);
        Joueur j2 = unJoueur(2L);
        when(joueurRepository.findById(1L)).thenReturn(Optional.of(j1));
        when(joueurRepository.findById(2L)).thenReturn(Optional.of(j2));
        when(partieRepository.save(any(Partie.class))).thenAnswer(inv -> {
            Partie p = inv.getArgument(0);
            p.setIdPartie(42L);
            return p;
        });

        FinPartieDTO dto = uneFinDePartie(100L, List.of(
                participant(1, 100, 2, true),
                participant(2, 50, 0, false)));

        PartieDetailDTO res = ladderService.enregistrerFinPartie(dto);

        assertThat(j1.getNbParties()).isEqualTo(1);
        assertThat(j1.getNbVictoires()).isEqualTo(1);
        assertThat(j2.getNbParties()).isEqualTo(1);
        assertThat(j2.getNbVictoires()).isEqualTo(0);

        assertThat(res.idPartie()).isEqualTo(42L);
        assertThat(res.participants()).hasSize(2);
    }

    @Test
    void enregistrerRenseigneLesChampsDeLaPartie() {
        when(partieRepository.existsByGameServiceId(100L)).thenReturn(false);
        when(joueurRepository.findById(anyLong())).thenReturn(Optional.of(unJoueur(1L)));
        when(partieRepository.save(any(Partie.class))).thenAnswer(inv -> {
            Partie p = inv.getArgument(0); p.setIdPartie(42L); return p;
        });

        ladderService.enregistrerFinPartie(uneFinDePartie(100L, List.of(participant(1, 100, 2, true))));

        ArgumentCaptor<Partie> captor = ArgumentCaptor.forClass(Partie.class);
        verify(partieRepository).save(captor.capture());
        Partie p = captor.getValue();
        assertThat(p.getGameServiceId()).isEqualTo(100L);
        assertThat(p.getIdSalon()).isEqualTo(1L);
        assertThat(p.getDateFin()).isNotNull();
        assertThat(p.getParticipations()).hasSize(1);
    }

    @Test
    void enregistrerSansVainqueurEstAutorise() {
        // cas : IA gagne → aucun humain n'est vainqueur
        when(partieRepository.existsByGameServiceId(100L)).thenReturn(false);
        Joueur j1 = unJoueur(1L);
        when(joueurRepository.findById(1L)).thenReturn(Optional.of(j1));
        when(partieRepository.save(any(Partie.class))).thenAnswer(inv -> {
            Partie p = inv.getArgument(0); p.setIdPartie(42L); return p;
        });

        FinPartieDTO dto = uneFinDePartie(100L, List.of(
                participant(1, 100, 0, false),
                participant(2, 50, 0, false)));

        when(joueurRepository.findById(2L)).thenReturn(Optional.of(unJoueur(2L)));

        ladderService.enregistrerFinPartie(dto);

        assertThat(j1.getNbVictoires()).isZero();
    }
    @Test
    void enregistrerCreeLeJoueurSiInconnu() {
        when(partieRepository.existsByGameServiceId(100L)).thenReturn(false);
        when(joueurRepository.findById(7L)).thenReturn(Optional.empty());
        when(partieRepository.save(any(Partie.class))).thenAnswer(inv -> {
            Partie p = inv.getArgument(0); p.setIdPartie(42L); return p;
        });

        ladderService.enregistrerFinPartie(uneFinDePartie(100L, List.of(participant(7, 100, 2, true))));

        ArgumentCaptor<Joueur> captor = ArgumentCaptor.forClass(Joueur.class);
        verify(joueurRepository).save(captor.capture());
        assertThat(captor.getValue().getIdJoueur()).isEqualTo(7L);
        assertThat(captor.getValue().getNbParties()).isEqualTo(1);
        assertThat(captor.getValue().getNbVictoires()).isEqualTo(1);
    }

    @Test
    void enregistrerConserveScoreEtTuilesRestantes() {
        when(partieRepository.existsByGameServiceId(100L)).thenReturn(false);
        when(joueurRepository.findById(1L)).thenReturn(Optional.of(unJoueur(1L)));
        when(partieRepository.save(any(Partie.class))).thenAnswer(inv -> inv.getArgument(0));

        ladderService.enregistrerFinPartie(uneFinDePartie(100L, List.of(participant(1, 100, 3, true))));

        ArgumentCaptor<Partie> captor = ArgumentCaptor.forClass(Partie.class);
        verify(partieRepository).save(captor.capture());
        Participation p = captor.getValue().getParticipations().get(0);
        assertThat(p.getTuilesRestantes()).isEqualTo(3);
        assertThat(p.getScore()).isEqualTo(100);
        assertThat(p.isVainqueur()).isTrue();
    }
    @Test
    void getLeaderboardDepartageParVictoiresPuisId() {
        Joueur j1 = unJoueur(1L); j1.setNbVictoires(1); j1.setNbParties(2);
        Joueur j2 = unJoueur(2L); j2.setNbVictoires(2); j2.setNbParties(4);
        Joueur j3 = unJoueur(3L); j3.setNbVictoires(2); j3.setNbParties(4);
        when(joueurRepository.findAll()).thenReturn(List.of(j3, j1, j2));

        List<JoueurStatsDTO> res = ladderService.getLeaderboard();

        assertThat(res).extracting(JoueurStatsDTO::getIdJoueur).containsExactly(2L, 3L, 1L);
        assertThat(res.get(0).getNbVictoires()).isEqualTo(2);
        assertThat(res.get(0).getNbPartieJouees()).isEqualTo(4);
    }


}
