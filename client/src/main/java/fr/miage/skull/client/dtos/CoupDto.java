package fr.miage.skull.client.dtos;

public record CoupDto(String coupType, String disqueType, int slotDisque, int encherirNb, long revelerPlayerId) {

    public static CoupDto placer(String disqueType) {
        return new CoupDto("PLACER_DISQUE", disqueType, 1, 1, 1);
    }

    public static CoupDto encherir(int nombre) {
        return new CoupDto("ENCHERIR", null, 1, nombre, 1);
    }

    public static CoupDto passer() {
        return new CoupDto("ENCHERE_PASSE", null, 1, 1, 1);
    }

    public static CoupDto reveler(long idJoueur) {
        return new CoupDto("REVELER", null, 1, 1, idJoueur);
    }

    public static CoupDto enlever(int slotDisque) {
        return new CoupDto("CHOIX_DISQUE_A_ENLEVER", null, slotDisque, 1, 1);
    }
}
