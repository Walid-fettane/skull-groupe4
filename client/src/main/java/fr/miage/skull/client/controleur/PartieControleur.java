package fr.miage.skull.client.controleur;

import fr.miage.skull.client.dtos.CoupDto;
import fr.miage.skull.client.dtos.SignalementDto;
import fr.miage.skull.client.modele.PartieModele;
import fr.miage.skull.client.modele.SessionModele;
import fr.miage.skull.client.proxy.GameProxy;
import fr.miage.skull.client.proxy.PlayerProxy;
import fr.miage.skull.client.proxy.ProxyException;
import fr.miage.skull.client.vues.PartieVue;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.util.Duration;

public class PartieControleur {

    private static final Duration INTERVALLE = Duration.millis(1500);

    private final PartieModele modele;
    private final SessionModele sessionModele;
    private final GameProxy gameProxy;
    private final PlayerProxy playerProxy;
    private final PartieVue vue;
    private final Runnable retour;
    private final Timeline rafraichissement;

    public PartieControleur(PartieModele modele, SessionModele sessionModele, GameProxy gameProxy,
                            PlayerProxy playerProxy, PartieVue vue, Runnable retour) {
        this.modele = modele;
        this.sessionModele = sessionModele;
        this.gameProxy = gameProxy;
        this.playerProxy = playerProxy;
        this.vue = vue;
        this.retour = retour;
        this.vue.setControleur(this);

        rafraichissement = new Timeline(new KeyFrame(INTERVALLE, e -> rafraichir()));
        rafraichissement.setCycleCount(Timeline.INDEFINITE);
        modele.addPropertyChangeListener(evt -> {
            if (modele.estTerminee() || modele.estExclu()) {
                arreter();
            }
        });
        rafraichir();
        rafraichissement.play();
    }

    public void arreter() {
        rafraichissement.stop();
    }

    public void placer(String typeDisque) {
        jouer(CoupDto.placer(typeDisque));
    }

    public void encherir(int nombre) {
        jouer(CoupDto.encherir(nombre));
    }

    public void passer() {
        jouer(CoupDto.passer());
    }

    public void reveler(long idJoueur) {
        jouer(CoupDto.reveler(idJoueur));
    }

    public void enlever(int slotDisque) {
        jouer(CoupDto.enlever(slotDisque));
    }

    public void signaler(Long idJoueurSignale, String raison) {
        if (modele.getIdGame() == null || idJoueurSignale == null) {
            vue.afficherErreur("Choisissez un joueur à signaler");
            return;
        }
        if (raison.isBlank()) {
            vue.afficherErreur("Indiquez une raison");
            return;
        }
        SignalementDto signalement = new SignalementDto(null, idJoueurSignale, modele.getIdGame(), raison.trim(), null);
        playerProxy.signaler(signalement, jeton())
                .subscribe(
                        cree -> {
                            vue.viderRaison();
                            vue.afficherInfo("Signalement envoyé, la partie continue");
                        },
                        erreur -> vue.afficherErreur(erreur.getMessage())
                );
    }

    public void quitter() {
        arreter();
        if (modele.estTerminee()) {
            retour.run();
            return;
        }
        gameProxy.quitterSalon(modele.getIdSalon(), jeton())
                .subscribe(
                        rien -> { },
                        erreur -> Platform.runLater(retour),
                        () -> Platform.runLater(retour)
                );
    }

    private void rafraichir() {
        if (modele.getIdGame() == null) {
            gameProxy.salon(modele.getIdSalon(), jeton())
                    .subscribe(modele::setSalon, erreur -> vue.afficherErreur(erreur.getMessage()));
        } else {
            gameProxy.partie(modele.getIdGame(), jeton())
                    .subscribe(modele::setEtat, this::traiterErreurPartie);
        }
    }

    private void jouer(CoupDto coup) {
        vue.bloquerCoups();
        gameProxy.jouerCoup(modele.getIdGame(), coup, jeton())
                .subscribe(
                        etat -> {
                            vue.effacerMessage();
                            modele.setEtat(etat);
                        },
                        erreur -> {
                            traiterErreurPartie(erreur);
                            vue.debloquerCoups();
                        }
                );
    }

    private void traiterErreurPartie(Throwable erreur) {
        if (erreur instanceof ProxyException e && e.getStatut() == 403) {
            modele.exclure();
            vue.afficherErreur("Vous n'êtes plus dans cette partie : après 15 s sans jouer, une IA vous remplace");
        } else {
            vue.afficherErreur(erreur.getMessage());
        }
    }

    private String jeton() {
        return sessionModele.getSession().jeton();
    }
}
