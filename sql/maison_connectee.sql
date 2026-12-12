-- =====================================================================
--  Maison connectée (simulée) – Script SQL (MySQL / MariaDB)
--  Partie 1 : création de la base et des tables
--  Partie 2 : données de démonstration
-- =====================================================================

CREATE DATABASE IF NOT EXISTS maison_connectee
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE maison_connectee;

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS journal, alerte, releve_consommation, action_regle,
    condition_regle, regle, action_scenario, scenario, appareil,
    type_appareil, piece, maison, utilisateur;
SET FOREIGN_KEY_CHECKS = 1;

-- ---------------------------------------------------------------------
--  PARTIE 1 : CRÉATION DES TABLES
-- ---------------------------------------------------------------------

CREATE TABLE utilisateur (
                             id                    INT AUTO_INCREMENT PRIMARY KEY,
                             nom                   VARCHAR(80)  NOT NULL,
                             prenom                VARCHAR(80)  NOT NULL,
                             email                 VARCHAR(150) NOT NULL UNIQUE,
                             mot_de_passe_hache    VARCHAR(100) NOT NULL,            -- hash BCrypt
                             role                  ENUM('ADMIN','RESIDENT') NOT NULL
) ENGINE=InnoDB;

CREATE TABLE maison (
                        id                    INT AUTO_INCREMENT PRIMARY KEY,
                        nom                   VARCHAR(100) NOT NULL,
                        adresse               VARCHAR(255) NOT NULL,
                        id_proprietaire       INT NOT NULL,
                        seuil_journalier_kwh  DOUBLE NOT NULL DEFAULT 20,
                        CONSTRAINT chk_seuil CHECK (seuil_journalier_kwh >= 0),
                        CONSTRAINT fk_maison_proprietaire FOREIGN KEY (id_proprietaire)
                            REFERENCES utilisateur(id) ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE TABLE piece (
                       id          INT AUTO_INCREMENT PRIMARY KEY,
                       nom         VARCHAR(80) NOT NULL,
                       type        VARCHAR(50) NOT NULL,
                       surface     DOUBLE NOT NULL,
                       id_maison   INT NOT NULL,
                       CONSTRAINT chk_surface CHECK (surface > 0),
                       CONSTRAINT fk_piece_maison FOREIGN KEY (id_maison)
                           REFERENCES maison(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE type_appareil (
                               id                    INT AUTO_INCREMENT PRIMARY KEY,
                               libelle               VARCHAR(80) NOT NULL UNIQUE,
                               puissance_par_defaut  DOUBLE NOT NULL DEFAULT 0,
                               essentiel             BOOLEAN NOT NULL DEFAULT FALSE
) ENGINE=InnoDB;

CREATE TABLE appareil (
                          id            INT AUTO_INCREMENT PRIMARY KEY,
                          nom           VARCHAR(100) NOT NULL,
                          id_type       INT NOT NULL,
                          id_piece      INT NOT NULL,
                          puissance_w   DOUBLE NOT NULL,
                          etat          BOOLEAN NOT NULL DEFAULT FALSE,           -- TRUE = allumé
                          parametre     DOUBLE NOT NULL DEFAULT 0,                -- intensité, température cible, position du volet
                          essentiel     BOOLEAN NOT NULL DEFAULT FALSE,
                          CONSTRAINT chk_puissance CHECK (puissance_w >= 0),
                          CONSTRAINT fk_appareil_type FOREIGN KEY (id_type)
                              REFERENCES type_appareil(id) ON DELETE RESTRICT,
                          CONSTRAINT fk_appareil_piece FOREIGN KEY (id_piece)
                              REFERENCES piece(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE scenario (
                          id           INT AUTO_INCREMENT PRIMARY KEY,
                          nom          VARCHAR(100) NOT NULL,
                          description  VARCHAR(255),
                          id_maison    INT NOT NULL,
                          CONSTRAINT fk_scenario_maison FOREIGN KEY (id_maison)
                              REFERENCES maison(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- RG8 : la suppression d'un appareil le retire des scénarios (CASCADE)
CREATE TABLE action_scenario (
                                 id               INT AUTO_INCREMENT PRIMARY KEY,
                                 id_scenario      INT NOT NULL,
                                 id_appareil      INT NOT NULL,
                                 etat_cible       BOOLEAN NOT NULL,
                                 parametre_cible  DOUBLE NOT NULL DEFAULT 0,
                                 CONSTRAINT fk_as_scenario FOREIGN KEY (id_scenario)
                                     REFERENCES scenario(id) ON DELETE CASCADE,
                                 CONSTRAINT fk_as_appareil FOREIGN KEY (id_appareil)
                                     REFERENCES appareil(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE regle (
                       id                  INT AUTO_INCREMENT PRIMARY KEY,
                       nom                 VARCHAR(120) NOT NULL,
                       id_maison           INT NOT NULL,
                       priorite            INT NOT NULL DEFAULT 1,
                       active              BOOLEAN NOT NULL DEFAULT TRUE,
                       delai_min_secondes  INT NOT NULL DEFAULT 60,            -- RG9 anti-boucle
                       CONSTRAINT chk_delai CHECK (delai_min_secondes >= 0),
                       CONSTRAINT fk_regle_maison FOREIGN KEY (id_maison)
                           REFERENCES maison(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE condition_regle (
                                 id         INT AUTO_INCREMENT PRIMARY KEY,
                                 id_regle   INT NOT NULL,
                                 type       ENUM('TEMPERATURE','LUMINOSITE','HEURE','CONSOMMATION') NOT NULL,
                                 operateur  ENUM('<','<=','>','>=','=','!=') NOT NULL,
                                 valeur     VARCHAR(20) NOT NULL,                        -- ex. '28', '22:00'
                                 CONSTRAINT fk_cr_regle FOREIGN KEY (id_regle)
                                     REFERENCES regle(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- Une action cible soit un appareil, soit un scénario (l'un des deux est NULL).
CREATE TABLE action_regle (
                              id               INT AUTO_INCREMENT PRIMARY KEY,
                              id_regle         INT NOT NULL,
                              id_appareil      INT NULL,
                              id_scenario      INT NULL,
                              etat_cible       BOOLEAN NOT NULL DEFAULT TRUE,
                              parametre_cible  DOUBLE NOT NULL DEFAULT 0,
                              CONSTRAINT fk_ar_regle FOREIGN KEY (id_regle)
                                  REFERENCES regle(id) ON DELETE CASCADE,
                              CONSTRAINT fk_ar_appareil FOREIGN KEY (id_appareil)
                                  REFERENCES appareil(id) ON DELETE CASCADE,
                              CONSTRAINT fk_ar_scenario FOREIGN KEY (id_scenario)
                                  REFERENCES scenario(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE releve_consommation (
                                     id           BIGINT AUTO_INCREMENT PRIMARY KEY,
                                     id_appareil  INT NOT NULL,
                                     date_heure   DATETIME NOT NULL,
                                     kwh          DOUBLE NOT NULL,
                                     CONSTRAINT chk_kwh CHECK (kwh >= 0),
                                     CONSTRAINT fk_rc_appareil FOREIGN KEY (id_appareil)
                                         REFERENCES appareil(id) ON DELETE CASCADE,
                                     INDEX idx_rc_appareil_date (id_appareil, date_heure)
) ENGINE=InnoDB;

CREATE TABLE alerte (
                        id          INT AUTO_INCREMENT PRIMARY KEY,
                        id_maison   INT NOT NULL,
                        message     VARCHAR(255) NOT NULL,
                        date_heure  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        lue         BOOLEAN NOT NULL DEFAULT FALSE,
                        CONSTRAINT fk_alerte_maison FOREIGN KEY (id_maison)
                            REFERENCES maison(id) ON DELETE CASCADE,
                        INDEX idx_alerte_maison_date (id_maison, date_heure)
) ENGINE=InnoDB;

CREATE TABLE journal (
                         id              BIGINT AUTO_INCREMENT PRIMARY KEY,
                         id_utilisateur  INT NULL,                                -- NULL = événement du système
                         type_evenement  VARCHAR(50) NOT NULL,                    -- CONNEXION, COMMANDE, REGLE, ALERTE...
                         detail          VARCHAR(500),
                         date_heure      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                         CONSTRAINT fk_journal_user FOREIGN KEY (id_utilisateur)
                             REFERENCES utilisateur(id) ON DELETE SET NULL,
                         INDEX idx_journal_type_date (type_evenement, date_heure)
) ENGINE=InnoDB;

-- Vue pour le tableau de bord : consommation par pièce et par jour
CREATE OR REPLACE VIEW v_conso_par_piece AS
SELECT p.id AS id_piece, p.nom AS piece, p.id_maison,
    DATE(r.date_heure) AS jour, ROUND(SUM(r.kwh), 3) AS kwh
FROM releve_consommation r
    JOIN appareil a ON a.id = r.id_appareil
    JOIN piece p    ON p.id = a.id_piece
GROUP BY p.id, p.nom, p.id_maison, DATE(r.date_heure);

-- ---------------------------------------------------------------------
--  PARTIE 2 : DONNÉES DE DÉMONSTRATION
--  Comptes de test : admin@maison.ma, sara@maison.ma, omar@maison.ma
--  Mot de passe de chacun : password
-- ---------------------------------------------------------------------

INSERT INTO utilisateur (id, nom, prenom, email, mot_de_passe_hache, role) VALUES
                                                                               (1, 'Admin',   'Super', 'admin@maison.ma', '$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi', 'ADMIN'),
                                                                               (2, 'Alaoui',  'Sara',  'sara@maison.ma',  '$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi', 'RESIDENT'),
                                                                               (3, 'Bennani', 'Omar',  'omar@maison.ma',  '$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi', 'RESIDENT');

INSERT INTO maison (id, nom, adresse, id_proprietaire, seuil_journalier_kwh) VALUES
    (1, 'Villa Alaoui', '12 rue des Orangers, Marrakech', 2, 7);

INSERT INTO piece (id, nom, type, surface, id_maison) VALUES
                                                          (1, 'Salon',         'SALON',         28.0, 1),
                                                          (2, 'Cuisine',       'CUISINE',       14.5, 1),
                                                          (3, 'Chambre',       'CHAMBRE',       16.0, 1),
                                                          (4, 'Salle de bain', 'SALLE_DE_BAIN',  7.5, 1);

INSERT INTO type_appareil (id, libelle, puissance_par_defaut, essentiel) VALUES
                                                                             (1, 'Lampe',       60,   FALSE),
                                                                             (2, 'Thermostat',  10,   TRUE),
                                                                             (3, 'Volet',       30,   FALSE),
                                                                             (4, 'Prise',       100,  FALSE),
                                                                             (5, 'Climatiseur', 1200, FALSE),
                                                                             (6, 'Caméra',      10,   TRUE);

-- parametre : intensité (%), température cible (°C) ou position du volet (%)
INSERT INTO appareil (id, nom, id_type, id_piece, puissance_w, etat, parametre, essentiel) VALUES
                                                                                               (1,  'Lampe salon',            1, 1, 60,   TRUE,  80,  FALSE),
                                                                                               (2,  'Thermostat salon',       2, 1, 10,   TRUE,  21,  TRUE),
                                                                                               (3,  'Volet salon',            3, 1, 30,   FALSE, 100, FALSE),
                                                                                               (4,  'Climatiseur salon',      5, 1, 1200, FALSE, 23,  FALSE),
                                                                                               (5,  'Prise TV salon',         4, 1, 150,  TRUE,  100, FALSE),
                                                                                               (6,  'Lampe cuisine',          1, 2, 40,   FALSE, 100, FALSE),
                                                                                               (7,  'Prise réfrigérateur',    4, 2, 120,  TRUE,  100, TRUE),
                                                                                               (8,  'Lampe chambre',          1, 3, 40,   FALSE, 60,  FALSE),
                                                                                               (9,  'Climatiseur chambre',    5, 3, 1000, FALSE, 24,  FALSE),
                                                                                               (10, 'Volet chambre',          3, 3, 30,   FALSE, 100, FALSE),
                                                                                               (11, 'Lampe salle de bain',    1, 4, 25,   FALSE, 100, FALSE),
                                                                                               (12, 'Caméra entrée',          6, 1, 10,   TRUE,  100, TRUE);

INSERT INTO scenario (id, nom, description, id_maison) VALUES
                                                           (1, 'Soirée cinéma',       'Ambiance tamisée et TV allumée',          1),
                                                           (2, 'Départ de la maison', 'Éteint tout sauf les appareils essentiels', 1),
                                                           (3, 'Nuit',                'Volets fermés et lumières éteintes',      1);

INSERT INTO action_scenario (id_scenario, id_appareil, etat_cible, parametre_cible) VALUES
                                                                                        (1, 1, TRUE,  20),
                                                                                        (1, 3, TRUE,  0),
                                                                                        (1, 5, TRUE,  100),
                                                                                        (2, 1, FALSE, 0),
                                                                                        (2, 6, FALSE, 0),
                                                                                        (2, 8, FALSE, 0),
                                                                                        (2, 4, FALSE, 0),
                                                                                        (2, 2, TRUE,  17),
                                                                                        (3, 1, FALSE, 0),
                                                                                        (3, 3, TRUE,  0),
                                                                                        (3, 10, TRUE, 0),
                                                                                        (3, 5, FALSE, 0);

INSERT INTO regle (id, nom, id_maison, priorite, active, delai_min_secondes) VALUES
                                                                                 (1, 'Allumer la lampe du salon si sombre', 1, 2, TRUE, 60),
                                                                                 (2, 'Climatiser le salon s''il fait chaud', 1, 3, TRUE, 120),
                                                                                 (3, 'Activer le scénario Nuit le soir',     1, 1, TRUE, 300),
                                                                                 (4, 'Éteindre la clim si frais',            1, 2, TRUE, 120),
                                                                                 (5, 'Éteindre la lampe chambre le matin',   1, 1, TRUE, 300);

INSERT INTO condition_regle (id_regle, type, operateur, valeur) VALUES
                                                                    (1, 'LUMINOSITE',  '<',  '30'),
                                                                    (2, 'TEMPERATURE', '>',  '28'),
                                                                    (3, 'HEURE',       '>=', '22:00'),
                                                                    (4, 'TEMPERATURE', '<',  '20'),
                                                                    (5, 'HEURE',       '>=', '07:00'),
                                                                    (5, 'LUMINOSITE',  '>',  '60');

INSERT INTO action_regle (id_regle, id_appareil, id_scenario, etat_cible, parametre_cible) VALUES
                                                                                               (1, 1,    NULL, TRUE,  80),
                                                                                               (2, 4,    NULL, TRUE,  23),
                                                                                               (3, NULL, 3,    TRUE,  0),
                                                                                               (4, 4,    NULL, FALSE, 0),
                                                                                               (5, 8,    NULL, FALSE, 0);

-- Historique de consommation (kWh) sur 3 jours
INSERT INTO releve_consommation (id_appareil, date_heure, kwh) VALUES
                                                                   (1,  NOW() - INTERVAL 1 DAY, 0.240), (1,  NOW() - INTERVAL 2 DAY, 0.300), (1,  NOW() - INTERVAL 3 DAY, 0.180),
                                                                   (4,  NOW() - INTERVAL 1 DAY, 3.600), (4,  NOW() - INTERVAL 2 DAY, 2.400), (4,  NOW() - INTERVAL 3 DAY, 4.800),
                                                                   (5,  NOW() - INTERVAL 1 DAY, 0.750), (5,  NOW() - INTERVAL 2 DAY, 0.600), (5,  NOW() - INTERVAL 3 DAY, 0.900),
                                                                   (7,  NOW() - INTERVAL 1 DAY, 0.960), (7,  NOW() - INTERVAL 2 DAY, 0.960), (7,  NOW() - INTERVAL 3 DAY, 0.960),
                                                                   (9,  NOW() - INTERVAL 1 DAY, 2.000), (9,  NOW() - INTERVAL 2 DAY, 1.000),
                                                                   (12, NOW() - INTERVAL 1 DAY, 0.240), (12, NOW() - INTERVAL 2 DAY, 0.240), (12, NOW() - INTERVAL 3 DAY, 0.240);

INSERT INTO alerte (id_maison, message, date_heure, lue) VALUES
                                                             (1, 'Seuil journalier de 7 kWh dépassé : appareils non essentiels éteints.', NOW() - INTERVAL 1 DAY, TRUE),
                                                             (1, 'Règle « Climatiser le salon s''il fait chaud » déclenchée.',           NOW() - INTERVAL 3 HOUR, FALSE);

INSERT INTO journal (id_utilisateur, type_evenement, detail, date_heure) VALUES
                                                                             (1,    'CONNEXION', 'Connexion de admin@maison.ma',                              NOW() - INTERVAL 5 DAY),
                                                                             (2,    'CONNEXION', 'Connexion de sara@maison.ma',                               NOW() - INTERVAL 1 DAY),
                                                                             (2,    'COMMANDE',  'Allumage de « Lampe salon » (intensité 80)',                NOW() - INTERVAL 1 DAY),
                                                                             (NULL, 'REGLE',     'Règle « Allumer la lampe du salon si sombre » déclenchée',  NOW() - INTERVAL 20 HOUR),
                                                                             (NULL, 'ALERTE',    'Seuil journalier dépassé, appareils non essentiels éteints', NOW() - INTERVAL 1 DAY);
INSERT INTO tarif (libelle, prix_kwh, heure_debut, heure_fin) VALUES
                                                                  ('HEURES_PLEINES',  1.2000, '06:00:00', '22:00:00'),
                                                                  ('HEURES_CREUSES',  0.9000, '22:00:00', '06:00:00');
-- RG4 : tarifs heures pleines et heures creuses (DH par kWh)
CREATE TABLE tarif (
                       id           INT AUTO_INCREMENT PRIMARY KEY,
                       libelle      ENUM('HEURES_PLEINES','HEURES_CREUSES') NOT NULL UNIQUE,
                       prix_kwh     DECIMAL(6,4) NOT NULL,
                       heure_debut  TIME NOT NULL,
                       heure_fin    TIME NOT NULL,
                       CONSTRAINT chk_prix CHECK (prix_kwh >= 0)
) ENGINE=InnoDB;
CREATE TABLE journal (
                         id              BIGINT AUTO_INCREMENT PRIMARY KEY,
                         id_utilisateur  INT NULL,
                         id_maison       INT NULL,
                         type_evenement  VARCHAR(50) NOT NULL,
                         detail          VARCHAR(500),
                         date_heure      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                         CONSTRAINT fk_journal_user FOREIGN KEY (id_utilisateur)
                             REFERENCES utilisateur(id) ON DELETE SET NULL,
                         CONSTRAINT fk_journal_maison FOREIGN KEY (id_maison)
                             REFERENCES maison(id) ON DELETE CASCADE,
                         INDEX idx_journal_type_date (type_evenement, date_heure)
) ENGINE=InnoDB;