package fr.miage.skull.dtos;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record InscriptionDTO(@NotBlank @Email String email, @NotBlank String motDePasse) {
}
