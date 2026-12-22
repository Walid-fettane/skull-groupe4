package fr.miage.skull.client.controleur;

import fr.miage.skull.client.dtos.HistoriqueDto;
import fr.miage.skull.client.dtos.SignalementDto;
import fr.miage.skull.client.modele.HistoriqueModele;
import fr.miage.skull.client.modele.Session;
import fr.miage.skull.client.modele.SessionModele;
import fr.miage.skull.client.proxy.LadderProxy;
import fr.miage.skull.client.proxy.PlayerProxy;
import fr.miage.skull.client.vues.HistoriqueVue;

public class HistoriqueControleur {

    private final HistoriqueModele modele;
    private final SessionModele sessionModele;
    private final LadderProxy ladderProxy;
    private final PlayerProxy playerProxy;
    private final HistoriqueVue vue;

    public HistoriqueControleur(HistoriqueModele modele, SessionModele sessionModele,
                                LadderProxy ladderProxy, PlayerProxy playerProxy, HistoriqueVue vue) {
        this.modele = modele;
        this.sessionModele = sessionModele;
        this.ladderProxy = ladderProxy;
        this.playerProxy = playerProxy;
        this.vue = vue;
        this.vue.setControleur(this);
        charger();
    }

    public void charger() {
        Session session = sessionModele.getSession();
        ladderProxy.historique(session.idJoueur(), session.jeton())
                .subscribe(
                        parties -> {
                            modele.setParties(parties);
                            vue.effacerMessage();
                        },
                        erreur -> vue.afficherErreur(erreur.getMessage())
                );
    }

    public void signaler(HistoriqueDto partie, String idTexte, String raison) {
        long idJoueurSignale;
        try {
            idJoueurSignale = Long.parseLong(idTexte.trim());
        } catch (NumberFormatException e) {
            vue.afficherErreur("L'id du joueur signalé doit être un nombre");
            return;
        }
        if (raison.isBlank()) {
            vue.afficherErreur("Indiquez une raison");
            return;
        }
        SignalementDto signalement = new SignalementDto(null, idJoueurSignale, partie.idPartie(), raison.trim(), null);
        playerProxy.signaler(signalement, sessionModele.getSession().jeton())
                .subscribe(
                        cree -> vue.afficherInfo("Signalement envoyé"),
                        erreur -> vue.afficherErreur(erreur.getMessage())
                );
    }
}
