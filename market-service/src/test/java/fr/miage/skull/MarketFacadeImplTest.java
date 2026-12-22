package fr.miage.skull;

import fr.miage.skull.dtos.AchatDTO;
import fr.miage.skull.exceptions.AchatInterditException;
import fr.miage.skull.exceptions.ConflitException;
import fr.miage.skull.exceptions.IntrouvableException;
import fr.miage.skull.facade.GenerateurCalcul;
import fr.miage.skull.facade.MarketFacadeImpl;
import fr.miage.skull.modele.Achat;
import fr.miage.skull.modele.Apparence;
import fr.miage.skull.modele.StatutAchat;
import fr.miage.skull.modele.StatutApparence;
import fr.miage.skull.repository.AchatRepository;
import fr.miage.skull.repository.ApparenceRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

// Tests unitaires : repositories et générateur simulés (Mockito)
@ExtendWith(MockitoExtension.class)
class MarketFacadeImplTest {

    @Mock ApparenceRepository apparenceRepository;
    @Mock AchatRepository achatRepository;
    @Mock GenerateurCalcul generateurCalcul;

    @InjectMocks MarketFacadeImpl facade;

    private Apparence verrouillee() {
        return new Apparence("Viking", "Scandinavie", "f.png", "c.png", StatutApparence.VERROUILLEE);
    }

    @Test
    void bonneReponseDebloqueLApparencePourTous() {
        Apparence apparence = verrouillee();
        Achat achat = new Achat(apparence, 1L, "7 x 8", 56);
        when(achatRepository.findById(10L)).thenReturn(Optional.of(achat));
        when(achatRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        AchatDTO resultat = facade.validerAchat(1L, 10L, 56);

        assertEquals(StatutAchat.VALIDE, resultat.statut());
        assertTrue(apparence.estDisponible());
    }

    @Test
    void mauvaiseReponseEchoueSansDebloquer() {
        Apparence apparence = verrouillee();
        Achat achat = new Achat(apparence, 1L, "7 x 8", 56);
        when(achatRepository.findById(10L)).thenReturn(Optional.of(achat));
        when(achatRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        AchatDTO resultat = facade.validerAchat(1L, 10L, 55);

        assertEquals(StatutAchat.ECHOUE, resultat.statut());
        assertFalse(apparence.estDisponible());
    }

    @Test
    void impossibleDAcheterUneApparenceDejaDisponible() {
        Apparence disponible = new Apparence("Classique", "Skull", "f.png", "c.png", StatutApparence.DISPONIBLE);
        when(apparenceRepository.findById(1L)).thenReturn(Optional.of(disponible));

        assertThrows(ConflitException.class, () -> facade.commencerAchat(1L, 1L));
        verify(achatRepository, never()).save(any());
    }

    @Test
    void impossibleDeValiderLAchatDUnAutreJoueur() {
        Achat achatDuJoueur1 = new Achat(verrouillee(), 1L, "7 x 8", 56);
        when(achatRepository.findById(10L)).thenReturn(Optional.of(achatDuJoueur1));

        assertThrows(AchatInterditException.class, () -> facade.validerAchat(2L, 10L, 56));
        verify(achatRepository, never()).save(any());
    }

    @Test
    void commencerUnAchatRenvoieLeCalculAResoudre() {
        when(apparenceRepository.findById(4L)).thenReturn(Optional.of(verrouillee()));
        when(generateurCalcul.generer()).thenReturn(new GenerateurCalcul.Calcul("7 x 8", 56));
        when(achatRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        AchatDTO achat = facade.commencerAchat(1L, 4L);

        assertEquals("7 x 8", achat.operation());
        assertEquals(StatutAchat.EN_ATTENTE, achat.statut());
    }

    @Test
    void impossibleDAcheterUneApparenceInconnue() {
        when(apparenceRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(IntrouvableException.class, () -> facade.commencerAchat(1L, 99L));
        verify(achatRepository, never()).save(any());
    }

    @Test
    void impossibleDeValiderUnAchatInconnu() {
        when(achatRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(IntrouvableException.class, () -> facade.validerAchat(1L, 99L, 56));
    }

    @Test
    void impossibleDeValiderUnAchatDejaTermine() {
        Achat achat = new Achat(verrouillee(), 1L, "7 x 8", 56);
        achat.echouer();
        when(achatRepository.findById(10L)).thenReturn(Optional.of(achat));

        assertThrows(ConflitException.class, () -> facade.validerAchat(1L, 10L, 56));
        assertEquals(StatutAchat.ECHOUE, achat.getStatut());
        verify(achatRepository, never()).save(any());
    }

    @Test
    void catalogueSansFiltreRenvoieTout() {
        when(apparenceRepository.findAll()).thenReturn(List.of(verrouillee(),
                new Apparence("Classique", "Skull", "f.png", "c.png", StatutApparence.DISPONIBLE)));

        assertEquals(2, facade.getApparences(null).size());
        verify(apparenceRepository, never()).findByStatut(any());
    }

    @Test
    void catalogueFiltreParStatut() {
        when(apparenceRepository.findByStatut(StatutApparence.VERROUILLEE)).thenReturn(List.of(verrouillee()));

        assertEquals("Viking", facade.getApparences(StatutApparence.VERROUILLEE).getFirst().nom());
        verify(apparenceRepository, never()).findAll();
    }
}
