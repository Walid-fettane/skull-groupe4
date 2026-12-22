package fr.miage.skull.service;

import fr.miage.skull.CoupDTO;
import fr.miage.skull.GameStateDTO;
import fr.miage.skull.GameStatus;
import fr.miage.skull.SignalementDTO;
import fr.miage.skull.exception.*;
import fr.miage.skull.model.Game;
import fr.miage.skull.model.Salon;
import fr.miage.skull.model.joueur.IJoueur;
import fr.miage.skull.model.repository.SalonRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class GameEngineService {

    private final Map<Long, Game> games = new ConcurrentHashMap<>();
    private final Set<Long> partiesEnregistrees = ConcurrentHashMap.newKeySet();
    private final AtomicLong sequenceGame = new AtomicLong();
    private final GameCreation gameCreation;
    private final LadderClient ladderClient;
    private final String urlPlayer = config("skull.player.url", "SKULL_PLAYER_URL", "http://localhost:8081");


    public GameEngineService(GameCreation gameCreation, LadderClient ladderClient) {
        this.gameCreation = gameCreation;
        this.ladderClient = ladderClient;
    }

    @Autowired
    public void reprendreNumerotation(SalonRepository salonRepository) {
        salonRepository.findAll().stream()
                .map(Salon::getIdGame)
                .filter(Objects::nonNull)
                .max(Long::compare)
                .ifPresent(sequenceGame::set);
    }

    public GameStateDTO creerPartie(int playerId, String username, long skinId, int nbJoueursMax, int nbIA)
            throws ConfigurationPartieInvalideException, DebutDeLaPartieImpossibleException {
        return creerPartie(playerId, username, skinId, nbJoueursMax, nbIA, null);
    }

    public GameStateDTO creerPartie(int playerId, String username, long skinId, int nbJoueursMax, int nbIA, Long idSalon)
            throws ConfigurationPartieInvalideException, DebutDeLaPartieImpossibleException {
        //On créé un joueur (le créateur de la partie)
        IJoueur createur = gameCreation.createPlayer(playerId, username, skinId);
        //On créé une partie en passant le créateur, un nb joueur max et un nombre d'IA souhaité
        Game game = gameCreation.createGame(createur, nbJoueursMax, nbIA);
        game.setId(sequenceGame.incrementAndGet());
        game.setIdSalon(idSalon);
        //On l'ajoute dans la mémoire
        games.put(game.getId(), game);
        //Si la partie est complète (un seul joueurs + seulement des IA) alors la partie peu commencer
        if (game.estComplete()) {
            game.commencerJeu();
        }
        enregistrerSiPartieTerminee(game);
        //On envoi l'état de la partie au créateur
        return game.getEtatPourJoueurId(playerId);
    }

    public GameStateDTO rejoindrePartie(long gameId, int playerId, String username, long skinId)
            throws GameNotFoundException, DebutDeLaPartieImpossibleException {
        //On cherche la partie (exception not found géré par trouverPartie()
        Game game = trouverPartie(gameId);
        //On ajoute le joueur à la partie
        game.ajouterJoueur(gameCreation.createPlayer(playerId, username, skinId));
        if (game.estComplete()) {
            //Si la partie devient complète alors on peut lancer le jeu
            game.commencerJeu();
        }
        enregistrerSiPartieTerminee(game);
        //On envoi le nouvel état au joueur ayant rejoint la partie
        return game.getEtatPourJoueurId(playerId);
    }

    public GameStateDTO getEtat(long gameId, int playerId) throws GameNotFoundException {
        Optional<Game> game = Optional.ofNullable(games.get(gameId));
        if(game.isEmpty()){
            //Si aucune partie n'existe sous cette id --> Exception
            throw new GameNotFoundException();
        }

        GameStateDTO etat = game.get().getEtatPourJoueurId(playerId);
        enregistrerSiPartieTerminee(game.get());
        return etat;
    }

    public void quitterPartie(long gameId, int playerId) {
        Game game = games.get(gameId);
        if (game == null) {
            return;
        }
        game.quitter(playerId);
        enregistrerSiPartieTerminee(game);
    }

    public GameStateDTO jouerCoup(long gameId, int playerId, CoupDTO coup) throws GameNotFoundException, JoueurElimineException, DejaRevelerSesDisquesException {
        //On cherche la partie avec l'id renseigné
        Optional<Game> game = Optional.ofNullable(games.get(gameId));
        if(game.isEmpty()){
            //Si aucune partie n'existe sous cette id --> Exception
            throw new GameNotFoundException();
        }
        //Si la partie est trouvé, on joue le coup, puis on renvoie le nouvel état de la partie
        game.get().jouerCoup(coup, playerId);
        enregistrerSiPartieTerminee(game.get());
        return game.get().getEtatPourJoueurId(playerId);
    }

    //Enlevé --> pas de besoin d'avoir dans le service les signalements, le client l'envoi direct au playerService
    /*
    public void signaler(long gameId, int playerId, SignalementDTO signalement) throws GameNotFoundException {
        Optional<Game> game = Optional.ofNullable(games.get(gameId));
        if(game.isEmpty()){
            //Si aucune partie n'existe sous cette id --> Exception
            throw new GameNotFoundException();
        }
        //On verif que le joueur qui signale est bien dans la partie
        if(!game.get().estJoueur(playerId)){
            throw new JoueurNonDansPartieException();
        }

        //On vérif que le joueur ne se signale pas lui-même
        if(playerId==signalement.joueurSignalerId()){
            throw new AutoSignalementException();
        }

        //On verif que le joueur signalé est bien dans la partie et est un Joueur (pour exclure JoueurIA)
        IJoueur joueurTarget = game.get().getJoueurParId(signalement.joueurSignalerId());
        if(joueurTarget == null){
            throw new JoueurNonDansPartieException();
        }
        if(joueurTarget.estIA()){
            throw new SignalementIAException();
        }


        //Appel service signalement
    }*/


    private void enregistrerSiPartieTerminee(Game game) {
        if (game.getStatus() != GameStatus.TERMINE || game.getIdSalon() == null) {
            return;
        }
        if (!partiesEnregistrees.add(game.getId())) {
            return;
        }
        ladderClient.enregistrerFinPartie(game.getFinPartieDTO());
    }

    private Game trouverPartie(long gameId) throws GameNotFoundException {
        return Optional.ofNullable(games.get(gameId))
                .orElseThrow(GameNotFoundException::new);
    }

    private static String config(String propriete, String variable, String parDefaut) {
        String valeur = System.getProperty(propriete);
        if (valeur == null || valeur.isBlank()) {
            valeur = System.getenv(variable);
        }
        return valeur == null || valeur.isBlank() ? parDefaut : valeur;
    }
}