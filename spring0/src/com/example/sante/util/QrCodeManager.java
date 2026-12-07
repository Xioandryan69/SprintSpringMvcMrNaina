package com.example.sante.util;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class QrCodeManager {

    private static final String BASE_DIR = "/home/andrianandrainy/temp/qrcode-data";

    public static Path getQrCodePath(int idPatient) {
        return Paths.get(
                BASE_DIR,
                "patient",
                String.valueOf(idPatient),
                "qrcoxe",
                "exame",
                idPatient + "-qrcode.jpeg");
    }

    public static Path getEmployeQrCodePath(int idEmploye) {
        return Paths.get(
                BASE_DIR,
                "employe",
                String.valueOf(idEmploye),
                "qrcode",
                idEmploye + "-qrcode.jpeg");
    }

    public static String formatPatientQrContent(int idPatient, String nom, String prenom) {
        String safeNom = nom != null ? nom.trim() : "";
        String safePrenom = prenom != null ? prenom.trim() : "";
        String fullName = (safeNom + " " + safePrenom).trim();
        return "Patient: " + fullName + " | ID: " + idPatient + "-QRcode";
    }

    public static Path generatePatientQrCode(int idPatient, String content) throws Exception {
        Path targetFile = getQrCodePath(idPatient);
        writeQrCodeJpeg(targetFile, content, 300, 300);
        return targetFile;
    }

    public static Path ensurePatientQrCodeExists(int idPatient, String content) throws Exception {
        Path targetFile = getQrCodePath(idPatient);
        if (Files.notExists(targetFile)) {
            return generatePatientQrCode(idPatient, content);
        }
        return targetFile;
    }

    public static boolean deletePatientQrCode(int idPatient) throws Exception {
        Path targetFile = getQrCodePath(idPatient);
        boolean deleted = Files.deleteIfExists(targetFile);
        deleteEmptyParentsUpToBase(targetFile.getParent());
        return deleted;
    }

    public static Path ensureEmployeQrCodeExists(int idEmploye, String content) throws Exception {
        Path targetFile = getEmployeQrCodePath(idEmploye);
        if (Files.notExists(targetFile)) {
            writeQrCodeJpeg(targetFile, content, 300, 300);
        }
        return targetFile;
    }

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
            ensureEmployeQrCodeExists(targetId, "Employe: " + emp.toString() + " | ID: " + targetId + "-QRcode");
            index++;
        }
    }

    private static void writeQrCodeJpeg(Path targetFile, String content, int width, int height) throws Exception {
        Files.createDirectories(targetFile.getParent());

        String payload = (content != null && !content.isEmpty()) ? content : "Patient:  | ID: 0-QRcode";

        Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
        hints.put(EncodeHintType.CHARACTER_SET, StandardCharsets.UTF_8.name());
        hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
        hints.put(EncodeHintType.MARGIN, 2);

        QRCodeWriter qrCodeWriter = new QRCodeWriter();
        BitMatrix bitMatrix = qrCodeWriter.encode(payload, BarcodeFormat.QR_CODE, width, height, hints);
        MatrixToImageWriter.writeToPath(bitMatrix, "JPEG", targetFile);
    }

    private static Integer extractIdIfPresent(Object obj) {
        try {
            var method = obj.getClass().getMethod("getId");
            Object val = method.invoke(obj);
            if (val instanceof Number) {
                return ((Number) val).intValue();
            }
        } catch (Exception ignored) {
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