package com.example.sante.service;

import com.example.sante.entity.Patient;
import com.example.sante.entity.Role;
import com.example.sante.util.QrCodeManager;
import framework.util.DatabaseConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import com.example.sante.messaging.QrMessageProducer;

public class PatientService {
    private final QrMessageProducer qrMessageProducer = new QrMessageProducer();

    public Patient authenticate(String username, String password) throws SQLException {
        String sql = "SELECT p.*, r.id AS r_id, r.libelle AS r_libelle " +
                "FROM patient p " +
                "LEFT JOIN role r ON p.role = r.id " +
                "WHERE p.username = ? AND p.password = ?";
        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, username);
            stmt.setString(2, password);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    Patient p = mapRow(rs);
                    ensureQrCodeSilently(p);
                    return p;
                }
            }
        }
        return null;
    }

    public Patient findById(int id) throws SQLException {
        String sql = "SELECT p.*, r.id AS r_id, r.libelle AS r_libelle " +
                "FROM patient p " +
                "LEFT JOIN role r ON p.role = r.id " +
                "WHERE p.id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    Patient p = mapRow(rs);
                    ensureQrCodeSilently(p);
                    return p;
                }
            }
        }
        return null;
    }

    public List<Patient> findAll() throws SQLException {
        List<Patient> patients = new ArrayList<>();
        String sql = "SELECT p.*, r.id AS r_id, r.libelle AS r_libelle " +
                "FROM patient p " +
                "LEFT JOIN role r ON p.role = r.id " +
                "ORDER BY p.id DESC";
        try (Connection conn = DatabaseConnection.getConnection();
                Statement stmt = conn.createStatement();
                ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                Patient p = mapRow(rs);
                ensureQrCodeSilently(p);
                patients.add(p);
            }
        }
        return patients;
    }

    public void save(Patient patient) throws SQLException {
        String sql = "INSERT INTO patient (nom, prenom, age, telephone, username, password, role) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setString(1, patient.getNom());
            stmt.setString(2, patient.getPrenom());
            stmt.setInt(3, patient.getAge());
            stmt.setString(4, (patient.getTelephone() == null || patient.getTelephone().trim().isEmpty())
                    ? null
                    : patient.getTelephone().trim());
            stmt.setString(5, patient.getUsername());
            stmt.setString(6, patient.getPassword());

            int roleId = (patient.getRole() != null && patient.getRole().getId() > 0)
                    ? patient.getRole().getId()
                    : 3;
            stmt.setInt(7, roleId);
            stmt.executeUpdate();

            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    patient.setId(keys.getInt(1));
                }
            }
        }


        if (patient.getId() > 0) {
            try {
                qrMessageProducer.publishPatientQrRequest(
                        patient.getId(),
                        patient.getNom(),
                        patient.getPrenom()
                );
            } catch (Exception e) {
                System.err.println("[PatientService] Publication RabbitMQ impossible pour patient "
                        + patient.getId() + ", repli local : " + e.getMessage());
                ensureQrCodeSilently(patient);
            }
        }
    }

    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM patient WHERE id = ?";
        boolean deleted;
        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            deleted = stmt.executeUpdate() > 0;
        }

        if (deleted) {
            try {
                QrCodeManager.deletePatientQrCode(id);
            } catch (Exception e) {
                System.err.println("[PatientService] Impossible de supprimer le QR code du patient " + id + " : "
                        + e.getMessage());
            }
        }
        return deleted;
    }

    private void ensureQrCodeSilently(Patient p) {
        if (p == null || p.getId() <= 0) {
            return;
        }
        try {
            String content = QrCodeManager.formatPatientQrContent(p.getId(), p.getNom(), p.getPrenom());
            QrCodeManager.ensurePatientQrCodeExists(p.getId(), content);
        } catch (Exception e) {
            System.err.println("[PatientService] Impossible de générer le QR code du patient " + p.getId() + " : "
                    + e.getMessage());
        }
    }

    private Patient mapRow(ResultSet rs) throws SQLException {
        Patient p = new Patient();
        p.setId(rs.getInt("id"));
        p.setNom(rs.getString("nom"));
        p.setPrenom(rs.getString("prenom"));
        p.setAge(rs.getInt("age"));
        p.setTelephone(rs.getString("telephone"));
        p.setUsername(rs.getString("username"));
        p.setPassword(rs.getString("password"));

        Role r = new Role();
        r.setId(rs.getInt("r_id"));
        r.setLibelle(rs.getString("r_libelle"));
        p.setRole(r);

        return p;
    }
}