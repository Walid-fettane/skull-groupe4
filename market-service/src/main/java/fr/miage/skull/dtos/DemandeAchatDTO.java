package fr.miage.skull.dtos;

import jakarta.validation.constraints.NotNull;

// Corps de POST /api/v1/achats : {"idApparence": 3}
public record DemandeAchatDTO(@NotNull Long idApparence) {
}
