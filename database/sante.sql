CREATE DATABASE IF NOT EXISTS devdb
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE devdb;

-- Ces tables s'ajoutent a la table patient deja utilisee par spring0.
CREATE TABLE IF NOT EXISTS consultation (
    id INT AUTO_INCREMENT PRIMARY KEY,
    patient_id INT NOT NULL,
    date_consultation DATETIME NOT NULL,
    motif VARCHAR(255),
    notes TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_consultation_patient
        FOREIGN KEY (patient_id) REFERENCES patient(id)
        ON DELETE CASCADE,
    INDEX idx_consultation_patient_date (patient_id, date_consultation)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS parametre_vital (
    id INT AUTO_INCREMENT PRIMARY KEY,
    consultation_id INT NOT NULL,
    temperature_c DECIMAL(4, 1),
    tension_systolique SMALLINT UNSIGNED,
    tension_diastolique SMALLINT UNSIGNED,
    poids_kg DECIMAL(5, 2),
    pouls_bpm SMALLINT UNSIGNED,
    mesure_le DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_parametre_consultation
        FOREIGN KEY (consultation_id) REFERENCES consultation(id)
        ON DELETE CASCADE,
    CONSTRAINT chk_parametre_temperature
        CHECK (temperature_c IS NULL OR temperature_c > 0),
    CONSTRAINT chk_parametre_poids
        CHECK (poids_kg IS NULL OR poids_kg > 0),
    CONSTRAINT chk_parametre_pouls
        CHECK (pouls_bpm IS NULL OR pouls_bpm > 0),
    INDEX idx_parametre_consultation_mesure (consultation_id, mesure_le)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS medicament (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nom VARCHAR(150) NOT NULL,
    principe_actif VARCHAR(150),
    dosage VARCHAR(100),
    forme_pharmaceutique VARCHAR(100),
    presentation ENUM('PLAQUETTE', 'UNITE') NOT NULL,
    quantite_stock INT UNSIGNED NOT NULL DEFAULT 0,
    actif BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_medicament_nom (nom)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS ordonnance (
    id INT AUTO_INCREMENT PRIMARY KEY,
    patient_id INT NOT NULL,
    consultation_id INT,
    date_ordonnance DATE NOT NULL,
    docteur VARCHAR(150) NOT NULL,
    etablissement_medical VARCHAR(200) NOT NULL,
    notes TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_ordonnance_patient
        FOREIGN KEY (patient_id) REFERENCES patient(id)
        ON DELETE CASCADE,
    CONSTRAINT fk_ordonnance_consultation
        FOREIGN KEY (consultation_id) REFERENCES consultation(id)
        ON DELETE SET NULL,
    INDEX idx_ordonnance_patient_date (patient_id, date_ordonnance)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS ordonnance_medicament (
    id INT AUTO_INCREMENT PRIMARY KEY,
    ordonnance_id INT NOT NULL,
    medicament_id INT NOT NULL,
    posologie TEXT NOT NULL,
    quantite_prescrite DECIMAL(10, 2) NOT NULL,
    duree_jours SMALLINT UNSIGNED,
    instructions TEXT,
    CONSTRAINT fk_ordonnance_medicament_ordonnance
        FOREIGN KEY (ordonnance_id) REFERENCES ordonnance(id)
        ON DELETE CASCADE,
    CONSTRAINT fk_ordonnance_medicament_medicament
        FOREIGN KEY (medicament_id) REFERENCES medicament(id),
    CONSTRAINT chk_quantite_prescrite
        CHECK (quantite_prescrite > 0),
    INDEX idx_ordonnance_medicament_medicament (medicament_id)
) ENGINE=InnoDB;
