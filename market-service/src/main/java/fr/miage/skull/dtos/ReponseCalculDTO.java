package fr.miage.skull.dtos;

import jakarta.validation.constraints.NotNull;

// Corps de POST /api/v1/achats/{idAchat}/validations : {"reponse": 56}
public record ReponseCalculDTO(@NotNull Integer reponse) {
}
