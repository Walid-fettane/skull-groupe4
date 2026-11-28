
PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS JOUEUR_STATS (
    idJoueur INTEGER PRIMARY KEY,
    nbVictoires INTEGER NOT NULL DEFAULT 0,
    nbParties INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS PARTIE (
   idPartie INTEGER PRIMARY KEY AUTOINCREMENT,
   idSalon INTEGER NOT NULL,
   dateFin TEXT,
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

INSERT OR IGNORE INTO JOUEUR_STATS (idJoueur, nbVictoires, nbParties) VALUES
    (1, 2, 3),
    (2, 1, 3),
    (3, 1, 2),
    (4, 0, 3),
    (5, 0, 2);

INSERT OR IGNORE INTO PARTIE (idPartie, idSalon, dateFin, gameServiceId) VALUES
    (1, 1, '2026-11-20 18:30:00', 101),
    (2, 1, '2026-11-21 20:15:00', 102),
    (3, 2, '2026-11-22 21:00:00', 103),
    (4, 2, '2026-11-25 19:45:00', 104);

INSERT OR IGNORE INTO historique_participation
(idPartie, idJoueur, score, est_gagnant, nbTuilesRestantes) VALUES
    (1, 1, 120, 1, 3),
    (1, 2,  80, 0, 0),
    (1, 3,  60, 0, 0),
    (2, 1,  50, 0, 0),
    (2, 2, 130, 1, 2),
    (2, 4,  70, 0, 0),
    (3, 2,  90, 0, 0),
    (3, 3, 140, 1, 4),
    (3, 4,  60, 0, 0),
    (3, 5,  40, 0, 0),
    (4, 1, 110, 1, 1),
    (4, 4,  70, 0, 0),
    (4, 5,  30, 0, 0);

