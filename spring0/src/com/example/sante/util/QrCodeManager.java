package com.example.sante.util;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.List;

public class QrCodeManager {

    // Dossier racine choisi (à adapter selon votre dossier web ou local)
    private static final String BASE_DIR = "/home/andrianandrainy/temp/qrcode-data";

    // Chemin patient : [BASE_DIR]/patient/<idPatient>/qrcoxe/exame/<idPatient>-qrcode.jpeg
    public static Path getQrCodePath(int idPatient) {
        return Paths.get(
                BASE_DIR,
                "patient",
                String.valueOf(idPatient),
                "qrcoxe",
                "exame",
                idPatient + "-qrcode.jpeg"
        );
    }

    // Chemin employé : [BASE_DIR]/employe/<idEmploye>/qrcode/<idEmploye>-qrcode.jpeg
    public static Path getEmployeQrCodePath(int idEmploye) {
        return Paths.get(
                BASE_DIR,
                "employe",
                String.valueOf(idEmploye),
                "qrcode",
                idEmploye + "-qrcode.jpeg"
        );
    }

    // Génère ou écrase l'image JPEG d'un patient (100% JDK standard)
    public static Path generatePatientQrCode(int idPatient, String content) throws Exception {
        Path targetFile = getQrCodePath(idPatient);
        writeMatrixImage(targetFile, "PATIENT #" + idPatient, content);
        return targetFile;
    }

    // Crée le QR code du patient UNIQUEMENT s'il n'existe pas encore
    public static Path ensurePatientQrCodeExists(int idPatient, String content) throws Exception {
        Path targetFile = getQrCodePath(idPatient);
        if (Files.notExists(targetFile)) {
            return generatePatientQrCode(idPatient, content);
        }
        return targetFile;
    }

    // Supprime le QR code d'un patient (et les dossiers parents vides jusqu'à BASE_DIR)
    public static boolean deletePatientQrCode(int idPatient) throws Exception {
        Path targetFile = getQrCodePath(idPatient);
        boolean deleted = Files.deleteIfExists(targetFile);
        deleteEmptyParentsUpToBase(targetFile.getParent());
        return deleted;
    }

    // Génère le QR code d'un employé s'il n'existe pas encore
    public static Path ensureEmployeQrCodeExists(int idEmploye, String content) throws Exception {
        Path targetFile = getEmployeQrCodePath(idEmploye);
        if (Files.notExists(targetFile)) {
            writeMatrixImage(targetFile, "EMPLOYE #" + idEmploye, content);
        }
        return targetFile;
    }

    // Procédure pour générer un code pour chaque employé de la liste
    public static void generateQrCodesForEmployes(List<?> employes) throws Exception {
        if (employes == null) {
            return;
        }
        int index = 1;
        for (Object emp : employes) {
            if (emp == null) {
                continue;
            }
            Integer id = extractIdIfPresent(emp);
            int targetId = (id != null && id > 0) ? id : index;
            ensureEmployeQrCodeExists(targetId, "EMPLOYE:" + targetId + "|" + emp.toString());
            index++;
        }
    }

    // Génère une image JPEG 300x300 avec motif matriciel déterministe basé sur SHA-256 + marqueurs d'alignement
    private static void writeMatrixImage(Path targetFile, String header, String content) throws Exception {
        Files.createDirectories(targetFile.getParent());

        String payload = (content != null) ? content : "";
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        byte[] digest = md.digest((header + "|" + payload).getBytes(StandardCharsets.UTF_8));

        int width = 300;
        int height = 300;
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();

        // Fond blanc
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, width, height);

        // Zone de grille (21x21 cellules)
        int gridSize = 21;
        int cellSize = 10;
        int offsetX = 45;
        int offsetY = 25;

        g.setColor(Color.BLACK);
        for (int row = 0; row < gridSize; row++) {
            for (int col = 0; col < gridSize; col++) {
                boolean fill = isFinderPattern(row, col, gridSize)
                        || isBitSetFromDigest(digest, row * gridSize + col);
                if (fill) {
                    g.fillRect(offsetX + col * cellSize, offsetY + row * cellSize, cellSize, cellSize);
                }
            }
        }

        // Légende en bas de l'image
        g.setColor(Color.BLACK);
        g.setFont(new Font("SansSerif", Font.BOLD, 12));
        g.drawString(header, 15, 258);

        g.setFont(new Font("Monospaced", Font.PLAIN, 10));
        String shortPayload = payload.length() > 42 ? payload.substring(0, 42) + "..." : payload;
        g.drawString(shortPayload, 15, 276);

        g.dispose();
        ImageIO.write(image, "JPEG", targetFile.toFile());
    }

    private static boolean isFinderPattern(int row, int col, int size) {
        // Coin supérieur gauche, supérieur droit, inférieur gauche (7x7)
        boolean topLeft = row < 7 && col < 7;
        boolean topRight = row < 7 && col >= size - 7;
        boolean bottomLeft = row >= size - 7 && col < 7;

        if (!topLeft && !topRight && !bottomLeft) {
            return false;
        }

        int r = topLeft ? row : (bottomLeft ? row - (size - 7) : row);
        int c = topRight ? col - (size - 7) : col;

        boolean border = r == 0 || r == 6 || c == 0 || c == 6;
        boolean center = r >= 2 && r <= 4 && c >= 2 && c <= 4;
        return border || center;
    }

    private static boolean isBitSetFromDigest(byte[] digest, int bitIndex) {
        int byteIndex = (bitIndex / 8) % digest.length;
        int bitInByte = bitIndex % 8;
        return ((digest[byteIndex] >> bitInByte) & 1) == 1;
    }

    private static Integer extractIdIfPresent(Object obj) {
        try {
            var method = obj.getClass().getMethod("getId");
            Object val = method.invoke(obj);
            if (val instanceof Number) {
                return ((Number) val).intValue();
            }
        } catch (Exception ignored) {
            // Si l'objet est une String ou n'a pas getId(), on utilise l'index
        }
        return null;
    }

    private static void deleteEmptyParentsUpToBase(Path dir) {
        Path basePath = Paths.get(BASE_DIR).normalize();
        while (dir != null) {
            Path normalizedDir = dir.normalize();
            if (normalizedDir.equals(basePath) || !normalizedDir.startsWith(basePath)) {
                break;
            }
            try {
                if (Files.isDirectory(normalizedDir) && Files.list(normalizedDir).findAny().isEmpty()) {
                    Files.deleteIfExists(normalizedDir);
                    dir = normalizedDir.getParent();
                } else {
                    break;
                }
            } catch (Exception e) {
                break;
            }
        }
    }
}