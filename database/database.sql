-- 1. Création de la base de données
CREATE DATABASE IF NOT EXISTS entreprise_db
    CHARACTER SET utf8mb4 
    COLLATE utf8mb4_unicode_ci;

-- 2. Sélection de la base de données
USE entreprise_db;
USE devdb;

-- 3. Création de la table 'employe'

DROP TABLE employe;
DELETE * TABLE FROM  employe;
CREATE TABLE IF NOT EXISTS employe (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nom VARCHAR(100) NOT NULL,
    prenom VARCHAR(100) NOT NULL,
    email VARCHAR(150) UNIQUE,
    poste VARCHAR(100),
    salaire DOUBLE,
    date_embauche DATE DEFAULT (CURRENT_DATE),
    addresse_id INT,
    FOREIGN KEY (addresse_id) REFERENCES addresse(id)
);

INSERT INTO addresse (addresse) VALUES
('123 Rue de la Paix, Antananarivo'),
('456 Avenue des Champs, Antsirabe');
-- 4. Insertion de données de test
INSERT INTO employe (nom, prenom, email, poste, salaire) VALUES
('Rabe', 'Soa', 'soa.rabe@example.com', 'Développeur Java', 2500000.00),
('Rakoto', 'Jean', 'jean.rakoto@example.com', 'Chef de Projet', 3500000.00),
('Andria', 'Mina', 'mina.andria@example.com', 'Designer UX', 2000000.00);


CREATE TABLE IF NOT EXISTS addresse (
    id INT AUTO_INCREMENT PRIMARY KEY,
    addresse VARCHAR(150) NOT NULL
);



CREATE TABLE  IF NOT EXISTS role (
    id INT AUTO_INCREMENT PRIMARY KEY,
    libelle VARCHAR(100)
);

INSERT role (libelle)VALUES 
('admin'),('medecin'),('patient');
CREATE TABLE IF NOT EXISTS patient(
    id INT AUTO_INCREMENT PRIMARY KEY,
    nom VARCHAR(100) NOT NULL,
    prenom VARCHAR(100) NOT NULL,
    age INT NOT NULL CHECK(age>=0),
    telephone VARCHAR(30) UNIQUE,
    username VARCHAR(100) NOT NULL,
    password VARCHAR(255) NOT NULL,
    role INT DEFAULT 2,

    CONSTRAINT fk_patient_role FOREIGN KEY (role) REFERENCES  role(id)

);

INSERT INTO patient (nom, prenom, age, telephone, username, password, role) VALUES
('Rakoto', 'Jean', 32, '0340000001', 'admin', 'admin123',3),
('Randria', 'Soa', 28, '0340000002', 'medecin1', 'med123', 3),
('Rabe', 'Hery', 24, '0340000003', 'patient1', 'pat123',3);


