
PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS JOUEUR_STATS (
    idJoueur INTEGER PRIMARY KEY,
    nbVictoires INTEGER NOT NULL DEFAULT 0,
    nbParties INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS PARTIE (
   idPartie INTEGER PRIMARY KEY AUTOINCREMENT,
   idSalon INTEGER NOT NULL,
   dateFin INTEGER,
   gameServiceId INTEGER UNIQUE
);

CREATE TABLE IF NOT EXISTS historique_participation (
    idPartie INTEGER NOT NULL,
    idJoueur INTEGER NOT NULL,
    score INTEGER NOT NULL DEFAULT 0,
    est_gagnant INTEGER NOT NULL DEFAULT 0,
    nbTuilesRestantes INTEGER NOT NULL DEFAULT 0,
    PRIMARY KEY (idJoueur, idPartie),
    FOREIGN KEY (idPartie) REFERENCES PARTIE(idPartie),
    FOREIGN KEY (idJoueur) REFERENCES JOUEUR_STATS(idJoueur)
);

CREATE INDEX IF NOT EXISTS idx_participation_joueur
    ON historique_participation(idJoueur);
