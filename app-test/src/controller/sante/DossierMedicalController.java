package controller.sante;

import com.example.sante.entity.Patient;
import com.example.sante.service.DossierMedicalService;
import com.example.sante.service.PatientService;
import framework.annotation.Auth;
import framework.annotation.Controller;
import framework.annotation.Get;
import framework.annotation.UrlMapping;
import framework.util.ModelView;
import framework.util.MySession;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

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
        view.addItem("consultations", dossierService.findConsultations(id));
        view.addItem("parametres", dossierService.findParametres(id));
        view.addItem("ordonnances", dossierService.findOrdonnances(id));
        return view;
    }

    @Get("/qr-scanner")
    public ModelView scannerQr() {
        return new ModelView("qr-scanner.jsp");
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
        view.addItem("consultations", dossierService.findConsultations(patient.getId()));
        view.addItem("parametres", dossierService.findParametres(patient.getId()));
        view.addItem("ordonnances", dossierService.findOrdonnances(patient.getId()));
        view.addItem("message", message);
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
