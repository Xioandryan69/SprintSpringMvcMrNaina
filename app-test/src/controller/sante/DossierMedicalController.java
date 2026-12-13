package controller.sante;

import com.example.sante.entity.Patient;
import com.example.sante.service.DossierMedicalService;
import com.example.sante.service.PatientService;
import com.example.sante.util.QrCodeManager;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.ChecksumException;
import com.google.zxing.FormatException;
import com.google.zxing.NotFoundException;
import com.google.zxing.Result;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import framework.annotation.Auth;
import framework.annotation.Controller;
import framework.annotation.Get;
import framework.annotation.UrlMapping;
import framework.util.DatabaseConnection;
import framework.util.ModelView;
import framework.util.MySession;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.Part;

import javax.imageio.ImageReader;
import javax.imageio.ImageIO;
import javax.imageio.stream.ImageInputStream;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Controller
@Auth(key = "userConnected")
public class DossierMedicalController {

    private final PatientService patientService = new PatientService();
    private final DossierMedicalService dossierService = new DossierMedicalService();

    @Get("/patient-dossier")
    public ModelView dossierPatient(int id, MySession session) throws Exception {
        if (!canViewPatient(session, id)) {
            return accessDenied();
        }
        Patient patient = patientService.findById(id);
        if (patient == null) {
            return patientNotFound();
        }

        ModelView view = new ModelView("patient-dossier.jsp");
        view.addItem("patient", patient);
        view.addItem("qrImage", QrCodeManager.getPatientQrCodeDataUri(id));
        view.addItem("consultations", dossierService.findConsultations(id));
        view.addItem("parametres", dossierService.findParametres(id));
        view.addItem("ordonnances", dossierService.findOrdonnances(id));
        return view;
    }

    @Get("/employe-dossier")
    public ModelView dossierEmploye(int id, MySession session) throws Exception {
        if (!isStaff(session)) {
            return accessDenied();
        }
        Map<String, Object> employe = findEmploye(id);
        if (employe == null) {
            return employeNotFound();
        }

        String contenuQr = QrCodeManager.formatEmployeQrContent(
                id, String.valueOf(employe.get("nom")), String.valueOf(employe.get("prenom")));
        QrCodeManager.ensureEmployeQrCodeExists(id, contenuQr);
        ModelView view = new ModelView("employe-dossier.jsp");
        view.addItem("employe", employe);
        view.addItem("qrImage", QrCodeManager.getEmployeQrCodeDataUri(id));
        return view;
    }

    @Get("/qr-scanner")
    public ModelView scannerQr(MySession session) {
        if (!isStaff(session)) {
            return accessDenied();
        }
        return new ModelView("qr-scanner.jsp");
    }

    @UrlMapping(value = "/qr-scanner/upload", method = "POST")
    public ModelView analyserQrJpeg(HttpServletRequest request, MySession session) throws Exception {
        if (!isStaff(session)) {
            return accessDenied();
        }

        Part imagePart = request.getPart("qrImage");
        if (imagePart == null || imagePart.getSize() == 0) {
            return scannerQrAvecErreur("Sélectionnez une image JPEG contenant un QR code.");
        }
        if (imagePart.getSize() > 10 * 1024 * 1024) {
            return scannerQrAvecErreur("L'image dépasse la limite de 10 Mo.");
        }

        byte[] imageBytes;
        try (java.io.InputStream input = imagePart.getInputStream()) {
            imageBytes = input.readAllBytes();
        }
        if (!isJpeg(imageBytes)) {
            return scannerQrAvecErreur("Le fichier sélectionné n'est pas une image JPEG valide.");
        }

        final String qrText;
        try {
            qrText = decodeQrJpeg(imageBytes);
        } catch (NotFoundException e) {
            return scannerQrAvecErreur("Aucun QR code lisible n'a été trouvé dans cette image.");
        } catch (ChecksumException | FormatException e) {
            return scannerQrAvecErreur("Le QR code de cette image est illisible ou endommagé.");
        } catch (IOException | IllegalArgumentException e) {
            return scannerQrAvecErreur("Impossible de lire les données de cette image JPEG.");
        }

        QrTarget target = extractQrTarget(qrText);
        if (target == null) {
            return scannerQrAvecErreur("Le QR code ne contient pas d'identifiant patient ou employé reconnu.");
        }

        if (target.employe) {
            Map<String, Object> employe = findEmploye(target.id);
            if (employe == null) {
                return scannerQrAvecErreur("Aucun employé ne correspond à l'identifiant lu dans le QR code.");
            }
            return employeeDossierView(employe);
        }

        Patient patient = patientService.findById(target.id);
        if (patient == null) {
            return scannerQrAvecErreur("Aucun patient ne correspond à l'identifiant lu dans le QR code.");
        }
        if (!canViewPatient(session, target.id)) {
            return accessDenied();
        }
        return dossierView(patient, "QR code reconnu : dossier du patient #" + target.id + ".");
    }

    @Get("/consultation-new")
    public ModelView nouvelleConsultation(int id, MySession session) throws Exception {
        if (!isStaff(session)) {
            return accessDenied();
        }
        Patient patient = patientService.findById(id);
        if (patient == null) {
            return patientNotFound();
        }
        return consultationForm(patient, null);
    }

    @UrlMapping(value = "/consultation-save", method = "POST")
    public ModelView enregistrerConsultation(
            int patientId,
            String dateConsultation,
            String motif,
            String notes,
            String temperature,
            String tensionSystolique,
            String tensionDiastolique,
            String poids,
            String pouls,
            MySession session) throws Exception {
        if (!isStaff(session)) {
            return accessDenied();
        }
        Patient patient = patientService.findById(patientId);
        if (patient == null) {
            return patientNotFound();
        }

        try {
            dossierService.saveConsultation(
                    patientId, dateConsultation, motif, notes, temperature,
                    tensionSystolique, tensionDiastolique, poids, pouls);
            return dossierView(patient, "Consultation et paramètres enregistrés.");
        } catch (IllegalArgumentException e) {
            return consultationForm(patient, e.getMessage());
        }
    }

    @Get("/medicaments")
    public ModelView medicaments(MySession session) throws Exception {
        if (!isStaff(session)) {
            return accessDenied();
        }
        ModelView view = new ModelView("medicament-list.jsp");
        view.addItem("medicaments", dossierService.findMedicaments());
        return view;
    }

    @Get("/medicament-form")
    public ModelView formulaireMedicament(Integer id, MySession session) throws Exception {
        if (!isStaff(session)) {
            return accessDenied();
        }
        ModelView view = new ModelView("medicament-form.jsp");
        view.addItem("medicament", id == null ? null : dossierService.findMedicament(id));
        return view;
    }

    @UrlMapping(value = "/medicament-save", method = "POST")
    public ModelView enregistrerMedicament(
            int id,
            String nom,
            String principeActif,
            String dosage,
            String formePharmaceutique,
            String presentation,
            int quantiteStock,
            boolean actif,
            MySession session) throws Exception {
        if (!isStaff(session)) {
            return accessDenied();
        }
        try {
            dossierService.saveMedicament(
                    id, nom, principeActif, dosage, formePharmaceutique, presentation,
                    quantiteStock, actif);
            return medicamentsAvecMessage("Médicament enregistré.");
        } catch (IllegalArgumentException e) {
            ModelView view = new ModelView("medicament-form.jsp");
            view.addItem("erreur", e.getMessage());
            view.addItem("medicament", Map.of(
                    "id", id,
                    "nom", nom == null ? "" : nom,
                    "principe_actif", principeActif == null ? "" : principeActif,
                    "dosage", dosage == null ? "" : dosage,
                    "forme_pharmaceutique", formePharmaceutique == null ? "" : formePharmaceutique,
                    "presentation", presentation == null ? "" : presentation,
                    "quantite_stock", quantiteStock,
                    "actif", actif));
            return view;
        }
    }

    @Get("/ordonnance-new")
    public ModelView nouvelleOrdonnance(int id, MySession session) throws Exception {
        if (!isStaff(session)) {
            return accessDenied();
        }
        Patient patient = patientService.findById(id);
        if (patient == null) {
            return patientNotFound();
        }
        return ordonnanceForm(patient, null);
    }

    @UrlMapping(value = "/ordonnance-save", method = "POST")
    public ModelView enregistrerOrdonnance(
            int patientId,
            String dateOrdonnance,
            String docteur,
            String etablissement,
            String notes,
            List<String> medicamentIds,
            List<String> posologies,
            List<String> quantites,
            List<String> durees,
            List<String> instructions,
            MySession session) throws Exception {
        if (!isStaff(session)) {
            return accessDenied();
        }
        Patient patient = patientService.findById(patientId);
        if (patient == null) {
            return patientNotFound();
        }
        try {
            dossierService.saveOrdonnance(
                    patientId, dateOrdonnance, docteur, etablissement, notes,
                    medicamentIds, posologies, quantites, durees, instructions);
            return dossierView(patient, "Ordonnance enregistrée.");
        } catch (IllegalArgumentException e) {
            return ordonnanceForm(patient, e.getMessage());
        }
    }

    private ModelView dossierView(Patient patient, String message) throws Exception {
        ModelView view = new ModelView("patient-dossier.jsp");
        view.addItem("patient", patient);
        view.addItem("qrImage", QrCodeManager.getPatientQrCodeDataUri(patient.getId()));
        view.addItem("consultations", dossierService.findConsultations(patient.getId()));
        view.addItem("parametres", dossierService.findParametres(patient.getId()));
        view.addItem("ordonnances", dossierService.findOrdonnances(patient.getId()));
        view.addItem("message", message);
        return view;
    }

    private ModelView employeeDossierView(Map<String, Object> employe) throws Exception {
        int id = ((Number) employe.get("id")).intValue();
        String contenuQr = QrCodeManager.formatEmployeQrContent(
                id, String.valueOf(employe.get("nom")), String.valueOf(employe.get("prenom")));
        QrCodeManager.ensureEmployeQrCodeExists(id, contenuQr);
        ModelView view = new ModelView("employe-dossier.jsp");
        view.addItem("employe", employe);
        view.addItem("qrImage", QrCodeManager.getEmployeQrCodeDataUri(id));
        return view;
    }

    private Map<String, Object> findEmploye(int id) throws Exception {
        String sql = "SELECT e.id, e.nom, e.prenom, e.email, e.poste, e.date_embauche, a.addresse "
                + "FROM employe e LEFT JOIN addresse a ON a.id = e.addresse_id WHERE e.id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return null;
                }
                Map<String, Object> employe = new java.util.LinkedHashMap<>();
                employe.put("id", resultSet.getInt("id"));
                employe.put("nom", resultSet.getString("nom"));
                employe.put("prenom", resultSet.getString("prenom"));
                employe.put("email", resultSet.getString("email"));
                employe.put("poste", resultSet.getString("poste"));
                employe.put("dateEmbauche", resultSet.getObject("date_embauche"));
                employe.put("addresse", resultSet.getString("addresse"));
                return employe;
            }
        }
    }

    private ModelView scannerQrAvecErreur(String error) {
        ModelView view = new ModelView("qr-scanner.jsp");
        view.addItem("erreur", error);
        return view;
    }

    private boolean isJpeg(byte[] imageBytes) {
        return imageBytes.length >= 3
                && (imageBytes[0] & 0xff) == 0xff
                && (imageBytes[1] & 0xff) == 0xd8
                && (imageBytes[2] & 0xff) == 0xff;
    }

    private String decodeQrJpeg(byte[] imageBytes)
            throws IOException, FormatException, ChecksumException, NotFoundException {
        try (ImageInputStream imageStream =
                     ImageIO.createImageInputStream(new ByteArrayInputStream(imageBytes))) {
            if (imageStream == null) {
                throw new IOException("Format d'image invalide.");
            }
            Iterator<ImageReader> readers = ImageIO.getImageReaders(imageStream);
            if (!readers.hasNext()) {
                throw new IOException("Format JPEG non pris en charge.");
            }

            ImageReader reader = readers.next();
            try {
                reader.setInput(imageStream, true, true);
                if (!"JPEG".equalsIgnoreCase(reader.getFormatName())) {
                    throw new IOException("Seules les images JPEG sont acceptées.");
                }
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width <= 0 || height <= 0 || width > 8000 || height > 8000
                        || (long) width * height > 32_000_000L) {
                    throw new IOException("Les dimensions de l'image sont trop grandes.");
                }
                BufferedImage image = reader.read(0);
                if (image == null) {
                    throw new IOException("Image JPEG vide.");
                }
                BinaryBitmap bitmap = new BinaryBitmap(
                        new HybridBinarizer(new BufferedImageLuminanceSource(image)));
                Result result = new com.google.zxing.qrcode.QRCodeReader().decode(bitmap);
                return result.getText();
            } finally {
                reader.dispose();
            }
        }
    }

    private QrTarget extractQrTarget(String qrText) {
        boolean employe = Pattern.compile("(?i)(employe-dossier|\\bemploy[eé]\\b)").matcher(qrText).find();
        Pattern[] patterns = {
                Pattern.compile("(?i)\\bID\\s*:\\s*(\\d+)\\b"),
                Pattern.compile("(?i)(?:/id/(?:patient|employe)/|[?&]id=)(\\d+)"),
                Pattern.compile("^\\s*(\\d+)\\s*$")
        };
        for (Pattern pattern : patterns) {
            Matcher matcher = pattern.matcher(qrText);
            if (matcher.find()) {
                try {
                    int id = Integer.parseInt(matcher.group(1));
                    return id > 0 ? new QrTarget(id, employe) : null;
                } catch (NumberFormatException e) {
                    return null;
                }
            }
        }
        return null;
    }

    private ModelView employeNotFound() {
        ModelView view = new ModelView("access-denied.jsp");
        view.addItem("erreur", "Employé introuvable.");
        return view;
    }

    private ModelView medicamentsAvecMessage(String message) throws Exception {
        ModelView view = new ModelView("medicament-list.jsp");
        view.addItem("medicaments", dossierService.findMedicaments());
        view.addItem("message", message);
        return view;
    }

    private ModelView consultationForm(Patient patient, String error) {
        ModelView view = new ModelView("consultation-form.jsp");
        view.addItem("patient", patient);
        view.addItem("dateConsultation", LocalDateTime.now().withSecond(0).withNano(0).toString());
        if (error != null) {
            view.addItem("erreur", error);
        }
        return view;
    }

    private ModelView ordonnanceForm(Patient patient, String error) throws Exception {
        ModelView view = new ModelView("ordonnance-form.jsp");
        view.addItem("patient", patient);
        List<Map<String, Object>> disponibles = new java.util.ArrayList<>();
        for (Map<String, Object> medicament : dossierService.findMedicaments()) {
            Object actif = medicament.get("actif");
            if (Boolean.TRUE.equals(actif) || "1".equals(String.valueOf(actif))
                    || "true".equalsIgnoreCase(String.valueOf(actif))) {
                disponibles.add(medicament);
            }
        }
        view.addItem("medicaments", disponibles);
        view.addItem("dateOrdonnance", LocalDate.now().toString());
        if (error != null) {
            view.addItem("erreur", error);
        }
        return view;
    }

    private boolean canViewPatient(MySession session, int patientId) {
        if (isStaff(session)) {
            return true;
        }
        Object connectedPatient = session.get("patientConnecte");
        return connectedPatient instanceof Patient
                && ((Patient) connectedPatient).getId() == patientId;
    }

    private boolean isStaff(MySession session) {
        Object role = session.get("userRole");
        return role != null && ("admin".equalsIgnoreCase(role.toString())
                || "medecin".equalsIgnoreCase(role.toString()));
    }

    private static class QrTarget {
        private final int id;
        private final boolean employe;

        private QrTarget(int id, boolean employe) {
            this.id = id;
            this.employe = employe;
        }
    }

    private ModelView accessDenied() {
        ModelView view = new ModelView("access-denied.jsp");
        view.addItem("erreur", "Vous n'avez pas les droits pour accéder à cette page.");
        return view;
    }

    private ModelView patientNotFound() {
        ModelView view = new ModelView("access-denied.jsp");
        view.addItem("erreur", "Patient introuvable.");
        return view;
    }
}
