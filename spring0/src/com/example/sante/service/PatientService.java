package com.example.sante.service;

import com.example.sante.entity.Patient;
import com.example.sante.entity.Role;
import framework.util.DatabaseConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class PatientService {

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
                    return mapRow(rs);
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
                patients.add(mapRow(rs));
            }
        }
        return patients;
    }

    public void save(Patient patient) throws SQLException {
        String sql = "INSERT INTO patient (nom, prenom, age, telephone, username, password, role) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, patient.getNom());
            stmt.setString(2, patient.getPrenom());
            stmt.setInt(3, patient.getAge());
            stmt.setString(4, (patient.getTelephone() == null || patient.getTelephone().trim().isEmpty())
                    ? null : patient.getTelephone().trim());
            stmt.setString(5, patient.getUsername());
            stmt.setString(6, patient.getPassword());

            int roleId = (patient.getRole() != null && patient.getRole().getId() > 0)
                    ? patient.getRole().getId()
                    : 3;
            stmt.setInt(7, roleId);
            stmt.executeUpdate();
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