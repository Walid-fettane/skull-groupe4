# skull-groupe4

le Projet : on développe le jeu Skull en ligne avec des web services Spring Boot, une authentification JWT, un client JavaFX et Docker.

## L'équipe

| Membre | Partie |
|---|---|
| Wissal OUCHEN | Responsable de l'interface graphique et de la mise en place sur Docker |
| Clément LANGLOIS | Responsable du moteur de jeu et de l'IA |
| Margerit DEL CARMEN VILLILO | Responsable des salons et du service classement |
| Walid FETTANE | Responsable de la gestion utilisateur et de la marketplace |

On a découpé le projet en 5 parties : PlayerService, GameService pour les salons, GameService pour le moteur de jeu et l'IA, LadderService avec MarketService, et enfin le client avec Docker.

## Ce qu'on peut faire

- créer un compte et se connecter
- créer un salon, le rejoindre ou le quitter
- jouer une partie de 3 à 6 joueurs, avec ou sans IA
- voir le classement et l'historique de ses parties
- débloquer des apparences dans la boutique, en répondant à un calcul
- signaler un joueur
- avec le compte administrateur : voir les signalements et bannir un joueur

Un joueur qui ne joue pas pendant 15 secondes est remplacé par une IA.

## Lancer le projet

Il faut Docker pour les services, et Java 21 + Maven pour le client.

### 1. Les services

À la racine du projet :

```
docker compose up --build
```

Le premier lancement est long, car Maven télécharge les dépendances. Les services sont prêts quand chacun affiche `Started ...Application`.

| Service | Adresse | Rôle |
|---|---|---|
| player-service | http://localhost:8081 | inscription, connexion, signalements, administration |
| game-service | http://localhost:8082 | salons, moteur de jeu et IA |
| ladder-service | http://localhost:8083 | classement et historique |
| market-service | http://localhost:8084 | marketplace |

- Arrêter : `docker compose down`
- Repartir de zéro : arrêter, puis supprimer le dossier `data/`

Si une ancienne version du projet a déjà été lancée, il faut supprimer le dossier `data/` avant de relancer.

### 2. Le client JavaFX

Dans un autre terminal, à la racine du projet :

```
mvn -pl client javafx:run
```

Ou avec le JAR :

```
mvn -pl client package
java -jar client/target/skull-client.jar
```

Pour jouer seul, créer une partie de 3 joueurs dont 2 IA : elle démarre tout de suite.
Pour jouer à plusieurs sur le même ordinateur, lancer plusieurs clients.

### 3. Compte administrateur

Il est créé au premier démarrage :

- email : `admin@skull.fr`
- mot de passe : `admin123`

## Organisation du code

| Dossier | Contenu |
|---|---|
| `common/common-dto` | les DTO partagés entre les services |
| `common/common-security` | la sécurité JWT, la même pour les 4 services |
| `player-service`, `game-service`, `ladder-service`, `market-service` | les 4 services |
| `client` | le client JavaFX |
| `docs/openapi` | les spécifications OpenAPI |

Le client suit l'architecture MVC :

| Package | Rôle |
|---|---|
| `vues` | affiche les écrans |
| `controleur` | reçoit les actions de l'utilisateur, appelle le proxy et met à jour le modèle |
| `modele` | garde les données de l'écran et prévient la vue quand elles changent |
| `proxy` | envoie les requêtes HTTP aux services |
| `dtos` | les données échangées avec les services |

## Les API

Les spécifications OpenAPI des 4 services sont dans le dossier `docs/openapi`.

Quand les services sont lancés, on peut aussi voir les routes avec Swagger :

- http://localhost:8081/swagger-ui.html
- http://localhost:8082/swagger-ui.html
- http://localhost:8083/swagger-ui.html
- http://localhost:8084/swagger-ui.html

Toutes les routes demandent un jeton JWT, sauf l'inscription et la connexion. Sans jeton, le service répond 401.

## Base de données

Chaque service a sa propre base SQLite, créée automatiquement au premier démarrage. Les bases sont dans le dossier `data/`, elles restent donc après un arrêt.

| Service | Base |
|---|---|
| player-service | `data/player.db` |
| game-service | `data/game.db` |
| ladder-service | `data/ladder.db` |
| market-service | `data/market.db` |

## Les tests

À la racine du projet :

```
mvn test
```

| Module | Nombre de tests |
|---|---|
| player-service | 31 |
| game-service | 291 |
| ladder-service | 37 |
| market-service | 26 |
| client | 7 |
| **Total** | **392** |

## Planning

| Lot | Date | Ce qu'on livre |
|---|---|---|
| 1 | 31 octobre | Inscription, connexion, compte admin, création d'un salon et accès à un salon, sauvegarde des données |
| 2 | 30 novembre | Une partie complète contre l'IA, la sécurité JWT, le remplacement par une IA quand un joueur quitte |
| 3 | 15 décembre | Historique, classement, marketplace, bannissement, docker-compose et rapport final |
| Après la soutenance | 23 décembre | Client en MVC, verbes HTTP revus, corrections, nouveaux tests et spécifications OpenAPI |
