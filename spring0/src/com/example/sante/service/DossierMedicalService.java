package com.example.sante.service;

import framework.util.DatabaseConnection;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class DossierMedicalService {

    public List<Map<String, Object>> findMedicaments() throws SQLException {
        String sql = "SELECT id, nom, principe_actif, dosage, forme_pharmaceutique, "
                + "presentation, quantite_stock, actif FROM medicament ORDER BY nom";
        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet resultSet = statement.executeQuery()) {
            return readRows(resultSet);
        }
    }

    public Map<String, Object> findMedicament(int id) throws SQLException {
        String sql = "SELECT id, nom, principe_actif, dosage, forme_pharmaceutique, "
                + "presentation, quantite_stock, actif FROM medicament WHERE id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? readRow(resultSet) : null;
            }
        }
    }

    public void saveMedicament(
            int id,
            String nom,
            String principeActif,
            String dosage,
            String formePharmaceutique,
            String presentation,
            int quantiteStock,
            boolean actif) throws SQLException {
        String cleanName = required(nom, "Le nom du médicament est obligatoire.");
        String cleanPresentation = required(presentation, "La présentation est obligatoire.");
        if (!"PLAQUETTE".equals(cleanPresentation) && !"UNITE".equals(cleanPresentation)) {
            throw new IllegalArgumentException("La présentation doit être une plaquette ou une unité.");
        }
        if (quantiteStock < 0) {
            throw new IllegalArgumentException("Le stock ne peut pas être négatif.");
        }

        if (id > 0) {
            String sql = "UPDATE medicament SET nom = ?, principe_actif = ?, dosage = ?, "
                    + "forme_pharmaceutique = ?, presentation = ?, quantite_stock = ?, actif = ? WHERE id = ?";
            try (Connection connection = DatabaseConnection.getConnection();
                    PreparedStatement statement = connection.prepareStatement(sql)) {
                bindMedicament(statement, cleanName, principeActif, dosage, formePharmaceutique,
                        cleanPresentation, quantiteStock, actif);
                statement.setInt(8, id);
                if (statement.executeUpdate() == 0) {
                    throw new IllegalArgumentException("Médicament introuvable.");
                }
            }
            return;
        }

        String sql = "INSERT INTO medicament "
                + "(nom, principe_actif, dosage, forme_pharmaceutique, presentation, quantite_stock, actif) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            bindMedicament(statement, cleanName, principeActif, dosage, formePharmaceutique,
                    cleanPresentation, quantiteStock, actif);
            statement.executeUpdate();
        }
    }

    public int saveConsultation(
            int patientId,
            String dateConsultation,
            String motif,
            String notes,
            String temperature,
            String tensionSystolique,
            String tensionDiastolique,
            String poids,
            String pouls) throws SQLException {
        LocalDateTime date = parseDateTime(dateConsultation);
        BigDecimal temperatureValue = optionalDecimal(temperature, "La température", 3, 1);
        BigDecimal poidsValue = optionalDecimal(poids, "Le poids", 3, 2);
        Integer systolique = optionalPositiveInteger(tensionSystolique, "La tension systolique");
        Integer diastolique = optionalPositiveInteger(tensionDiastolique, "La tension diastolique");
        Integer poulsValue = optionalPositiveInteger(pouls, "Le pouls");

        if ((systolique == null) != (diastolique == null)) {
            throw new IllegalArgumentException("Les deux valeurs de la tension artérielle sont requises.");
        }
        if (temperatureValue == null && poidsValue == null && systolique == null && poulsValue == null) {
            throw new IllegalArgumentException("Saisissez au moins un paramètre vital.");
        }

        String consultationSql = "INSERT INTO consultation (patient_id, date_consultation, motif, notes) "
                + "VALUES (?, ?, ?, ?)";
        String parametreSql = "INSERT INTO parametre_vital "
                + "(consultation_id, temperature_c, tension_systolique, tension_diastolique, poids_kg, pouls_bpm) "
                + "VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                int consultationId;
                try (PreparedStatement statement = connection.prepareStatement(
                        consultationSql, Statement.RETURN_GENERATED_KEYS)) {
                    statement.setInt(1, patientId);
                    statement.setTimestamp(2, Timestamp.valueOf(date));
                    statement.setString(3, blankToNull(motif));
                    statement.setString(4, blankToNull(notes));
                    statement.executeUpdate();
                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("La consultation a été enregistrée sans identifiant.");
                        }
                        consultationId = keys.getInt(1);
                    }
                }

                try (PreparedStatement statement = connection.prepareStatement(parametreSql)) {
                    statement.setInt(1, consultationId);
                    setDecimal(statement, 2, temperatureValue);
                    setInteger(statement, 3, systolique);
                    setInteger(statement, 4, diastolique);
                    setDecimal(statement, 5, poidsValue);
                    setInteger(statement, 6, poulsValue);
                    statement.executeUpdate();
                }
                connection.commit();
                return consultationId;
            } catch (SQLException e) {
                rollback(connection, e);
                throw e;
            } catch (RuntimeException e) {
                rollback(connection, e);
                throw e;
            }
        }
    }

    public List<Map<String, Object>> findConsultations(int patientId) throws SQLException {
        String sql = "SELECT id, date_consultation, motif, notes FROM consultation "
                + "WHERE patient_id = ? ORDER BY date_consultation DESC";
        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, patientId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return readRows(resultSet);
            }
        }
    }

    public List<Map<String, Object>> findParametres(int patientId) throws SQLException {
        String sql = "SELECT v.id, v.consultation_id, c.date_consultation, v.mesure_le, "
                + "v.temperature_c, v.tension_systolique, v.tension_diastolique, v.poids_kg, v.pouls_bpm "
                + "FROM parametre_vital v JOIN consultation c ON c.id = v.consultation_id "
                + "WHERE c.patient_id = ? ORDER BY v.mesure_le DESC";
        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, patientId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return readRows(resultSet);
            }
        }
    }

    public List<Map<String, Object>> findOrdonnances(int patientId) throws SQLException {
        String sql = "SELECT id, consultation_id, date_ordonnance, docteur, etablissement_medical, notes "
                + "FROM ordonnance WHERE patient_id = ? ORDER BY date_ordonnance DESC, id DESC";
        List<Map<String, Object>> ordonnances;
        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, patientId);
            try (ResultSet resultSet = statement.executeQuery()) {
                ordonnances = readRows(resultSet);
            }

            for (Map<String, Object> ordonnance : ordonnances) {
                ordonnance.put("medicaments", findLignesOrdonnance(
                        connection, ((Number) ordonnance.get("id")).intValue()));
            }
        }
        return ordonnances;
    }

    public int saveOrdonnance(
            int patientId,
            String dateOrdonnance,
            String docteur,
            String etablissement,
            String notes,
            List<String> medicamentIds,
            List<String> posologies,
            List<String> quantites,
            List<String> durees,
            List<String> instructions) throws SQLException {
        LocalDate date = parseDate(dateOrdonnance);
        String cleanDocteur = required(docteur, "Le nom du docteur est obligatoire.");
        String cleanEtablissement = required(etablissement, "L'établissement médical est obligatoire.");
        if (medicamentIds == null || medicamentIds.isEmpty()
                || posologies == null || quantites == null
                || durees == null || instructions == null
                || medicamentIds.size() != posologies.size()
                || medicamentIds.size() != quantites.size()
                || medicamentIds.size() != durees.size()
                || medicamentIds.size() != instructions.size()) {
            throw new IllegalArgumentException("Les lignes de médicaments de l'ordonnance sont incomplètes.");
        }

        List<PrescriptionLine> lignes = new ArrayList<>();
        for (int i = 0; i < medicamentIds.size(); i++) {
            String medicationId = medicamentIds.get(i);
            String posology = posologies.get(i);
            String quantity = quantites.get(i);
            String duration = durees.get(i);
            String instruction = instructions.get(i);
            if (isBlank(medicationId) && isBlank(posology) && isBlank(quantity)
                    && isBlank(duration) && isBlank(instruction)) {
                continue;
            }
            if (isBlank(medicationId)) {
                throw new IllegalArgumentException("Choisissez un médicament pour chaque ligne renseignée.");
            }
            int parsedMedicationId = parsePositiveId(medicationId, "Le médicament");
            String cleanPosology = required(posology, "La posologie est obligatoire.");
            BigDecimal parsedQuantity = optionalDecimal(quantity, "La quantité prescrite", 8, 2);
            if (parsedQuantity == null) {
                throw new IllegalArgumentException("La quantité prescrite est obligatoire.");
            }
            Integer parsedDuration = optionalPositiveInteger(duration, "La durée");
            lignes.add(new PrescriptionLine(
                    parsedMedicationId, cleanPosology, parsedQuantity, parsedDuration, blankToNull(instruction)));
        }
        if (lignes.isEmpty()) {
            throw new IllegalArgumentException("Ajoutez au moins un médicament à l'ordonnance.");
        }

        String ordonnanceSql = "INSERT INTO ordonnance "
                + "(patient_id, date_ordonnance, docteur, etablissement_medical, notes) VALUES (?, ?, ?, ?, ?)";
        String ligneSql = "INSERT INTO ordonnance_medicament "
                + "(ordonnance_id, medicament_id, posologie, quantite_prescrite, duree_jours, instructions) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                int ordonnanceId;
                try (PreparedStatement statement = connection.prepareStatement(
                        ordonnanceSql, Statement.RETURN_GENERATED_KEYS)) {
                    statement.setInt(1, patientId);
                    statement.setDate(2, java.sql.Date.valueOf(date));
                    statement.setString(3, cleanDocteur);
                    statement.setString(4, cleanEtablissement);
                    statement.setString(5, blankToNull(notes));
                    statement.executeUpdate();
                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("L'ordonnance a été enregistrée sans identifiant.");
                        }
                        ordonnanceId = keys.getInt(1);
                    }
                }

                try (PreparedStatement statement = connection.prepareStatement(ligneSql)) {
                    for (PrescriptionLine ligne : lignes) {
                        statement.setInt(1, ordonnanceId);
                        statement.setInt(2, ligne.medicamentId);
                        statement.setString(3, ligne.posologie);
                        statement.setBigDecimal(4, ligne.quantite);
                        if (ligne.dureeJours == null) {
                            statement.setNull(5, Types.SMALLINT);
                        } else {
                            statement.setInt(5, ligne.dureeJours);
                        }
                        statement.setString(6, ligne.instructions);
                        statement.addBatch();
                    }
                    statement.executeBatch();
                }
                connection.commit();
                return ordonnanceId;
            } catch (SQLException e) {
                rollback(connection, e);
                throw e;
            } catch (RuntimeException e) {
                rollback(connection, e);
                throw e;
            }
        }
    }

    private List<Map<String, Object>> findLignesOrdonnance(Connection connection, int ordonnanceId)
            throws SQLException {
        String sql = "SELECT om.medicament_id, m.nom, m.dosage, m.presentation, "
                + "om.posologie, om.quantite_prescrite, om.duree_jours, om.instructions "
                + "FROM ordonnance_medicament om JOIN medicament m ON m.id = om.medicament_id "
                + "WHERE om.ordonnance_id = ? ORDER BY om.id";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, ordonnanceId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return readRows(resultSet);
            }
        }
    }

    private void bindMedicament(
            PreparedStatement statement,
            String nom,
            String principeActif,
            String dosage,
            String formePharmaceutique,
            String presentation,
            int quantiteStock,
            boolean actif) throws SQLException {
        statement.setString(1, nom);
        statement.setString(2, blankToNull(principeActif));
        statement.setString(3, blankToNull(dosage));
        statement.setString(4, blankToNull(formePharmaceutique));
        statement.setString(5, presentation);
        statement.setInt(6, quantiteStock);
        statement.setBoolean(7, actif);
    }

    private List<Map<String, Object>> readRows(ResultSet resultSet) throws SQLException {
        List<Map<String, Object>> rows = new ArrayList<>();
        while (resultSet.next()) {
            rows.add(readRow(resultSet));
        }
        return rows;
    }

    private Map<String, Object> readRow(ResultSet resultSet) throws SQLException {
        Map<String, Object> row = new LinkedHashMap<>();
        for (int i = 1; i <= resultSet.getMetaData().getColumnCount(); i++) {
            row.put(resultSet.getMetaData().getColumnLabel(i), resultSet.getObject(i));
        }
        return row;
    }

    private LocalDateTime parseDateTime(String value) {
        try {
            return LocalDateTime.parse(required(value, "La date de consultation est obligatoire."));
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("La date de consultation est invalide.");
        }
    }

    private LocalDate parseDate(String value) {
        try {
            return LocalDate.parse(required(value, "La date de l'ordonnance est obligatoire."));
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("La date de l'ordonnance est invalide.");
        }
    }

    private BigDecimal optionalDecimal(String value, String label, int integerDigits, int scale) {
        if (isBlank(value)) {
            return null;
        }
        try {
            BigDecimal parsed = new BigDecimal(value.trim());
            if (parsed.signum() <= 0 || parsed.scale() > scale || parsed.precision() - parsed.scale() > integerDigits) {
                throw new IllegalArgumentException(label + " doit être positif et respecter le format attendu.");
            }
            return parsed;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(label + " doit être un nombre valide.");
        }
    }

    private Integer optionalPositiveInteger(String value, String label) {
        if (isBlank(value)) {
            return null;
        }
        return parsePositiveInteger(value, label);
    }

    private int parsePositiveInteger(String value, String label) {
        try {
            int parsed = Integer.parseInt(value.trim());
            if (parsed <= 0 || parsed > 65535) {
                throw new IllegalArgumentException(label + " doit être un entier positif valide.");
            }
            return parsed;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(label + " doit être un entier positif valide.");
        }
    }

    private int parsePositiveId(String value, String label) {
        try {
            int parsed = Integer.parseInt(value.trim());
            if (parsed <= 0) {
                throw new IllegalArgumentException(label + " est invalide.");
            }
            return parsed;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(label + " est invalide.");
        }
    }

    private void setDecimal(PreparedStatement statement, int index, BigDecimal value) throws SQLException {
        if (value == null) {
            statement.setNull(index, Types.DECIMAL);
        } else {
            statement.setBigDecimal(index, value);
        }
    }

    private void setInteger(PreparedStatement statement, int index, Integer value) throws SQLException {
        if (value == null) {
            statement.setNull(index, Types.INTEGER);
        } else {
            statement.setInt(index, value);
        }
    }

    private String required(String value, String message) {
        if (isBlank(value)) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }

    private String blankToNull(String value) {
        return isBlank(value) ? null : value.trim();
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private void rollback(Connection connection, Exception originalError) {
        try {
            connection.rollback();
        } catch (SQLException rollbackError) {
            originalError.addSuppressed(rollbackError);
        }
    }

    private static class PrescriptionLine {
        private final int medicamentId;
        private final String posologie;
        private final BigDecimal quantite;
        private final Integer dureeJours;
        private final String instructions;

        private PrescriptionLine(
                int medicamentId, String posologie, BigDecimal quantite, Integer dureeJours, String instructions) {
            this.medicamentId = medicamentId;
            this.posologie = posologie;
            this.quantite = quantite;
            this.dureeJours = dureeJours;
            this.instructions = instructions;
        }
    }
}
