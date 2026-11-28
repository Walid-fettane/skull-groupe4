package fr.miage.skull;

import fr.miage.skull.dtos.InscriptionDTO;
import fr.miage.skull.dtos.SignalementJoueurDTO;
import fr.miage.skull.exceptions.ActionImpossibleException;
import fr.miage.skull.exceptions.EmailDejaUtiliseException;
import fr.miage.skull.facade.PlayerFacadeImpl;
import fr.miage.skull.repository.JoueurRepository;
import fr.miage.skull.repository.SignalementRepository;
import fr.miage.skull.security.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;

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
}
