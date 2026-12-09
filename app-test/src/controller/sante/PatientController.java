package controller.sante;

import com.example.sante.entity.Patient;
import com.example.sante.entity.Role;
import com.example.sante.service.PatientService;
import com.example.sante.service.RoleService;
import framework.annotation.Auth;
import framework.annotation.Controller;
import framework.annotation.Get;
import framework.annotation.UrlMapping;
import framework.annotation.WebApi;
import framework.util.ModelView;
import framework.util.MySession;
import com.example.sante.messaging.ApiSecurityUtil;
import com.example.sante.messaging.QrMessageProducer;
import com.example.sante.util.QrCodeManager;
import jakarta.servlet.http.HttpServletRequest;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import java.util.List;

@Controller
public class PatientController {

    private final PatientService patientService = new PatientService();
    private final RoleService roleService = new RoleService();

    @Get("/patient-login")
    public ModelView showLogin() {
        return new ModelView("patient-login.jsp");
    }

    @UrlMapping(value = "/patient-login", method = "POST")
    public ModelView login(String username, String password, MySession session) throws Exception {
        Patient patient = patientService.authenticate(username, password);
        if (patient == null) {
            ModelView mv = new ModelView("patient-login.jsp");
            mv.addItem("erreur", "Identifiants invalides.");
            return mv;
        }

        String roleLibelle = (patient.getRole() != null && patient.getRole().getLibelle() != null)
                ? patient.getRole().getLibelle()
                : "patient";

        session.set("userConnected", patient.getUsername());
        session.set("userRole", roleLibelle);
        session.set("patientConnecte", patient);

        ModelView mv = new ModelView("patient-accueil.jsp");
        mv.addItem("patient", patient);
        return mv;
    }

    @Get("/patient-logout")
    public ModelView logout(MySession session) {
        session.remove("userConnected");
        session.remove("userRole");
        session.remove("patientConnecte");

        ModelView mv = new ModelView("patient-login.jsp");
        mv.addItem("message", "Déconnexion réussie.");
        return mv;
    }

    @Get("/patient-profil")
    @Auth(key = "userConnected")
    public ModelView profil(MySession session) {
        ModelView mv = new ModelView("patient-profil.jsp");
        mv.addItem("patient", session.get("patientConnecte"));
        return mv;
    }

    @Get("/patients")
    @Auth(key = "userRole", value = { "admin", "medecin" })
    public ModelView listPatients() throws Exception {
        List<Patient> patients = patientService.findAll();
        ModelView mv = new ModelView("patient-list.jsp");
        mv.addItem("patients", patients);
        return mv;
    }

    @Get("/patient-form")
    @Auth(key = "userRole", value = { "admin" })
    public ModelView showForm() throws Exception {
        List<Role> roles = roleService.findAll();
        ModelView mv = new ModelView("patient-form.jsp");
        mv.addItem("roles", roles);
        return mv;
    }

    @UrlMapping(value = "/patient-save", method = "POST")
    @Auth(key = "userRole", value = { "admin" })
    public ModelView savePatient(Patient patient) throws Exception {
        patientService.save(patient);
        List<Patient> patients = patientService.findAll();
        ModelView mv = new ModelView("patient-list.jsp");
        mv.addItem("patients", patients);
        mv.addItem("message", "Patient enregistré avec succès.");
        return mv;
    }
    @UrlMapping(value = "/patient-delete", method = "POST")

    @Auth(key = "userRole", value = { "admin" })
    public ModelView deletePatient(int id) throws Exception {
        boolean deleted = patientService.delete(id);
        List<Patient> patients = patientService.findAll();
        ModelView mv = new ModelView("patient-list.jsp");
        mv.addItem("patients", patients);
        mv.addItem("message", deleted
                ? "Patient #" + id + " et son QR code supprimés."
                : "Aucun patient trouvé avec l'ID #" + id + ".");
        return mv;
    }

    @Get("/api/patients")
    @WebApi
    public List<Patient> getAll() throws Exception {
        return patientService.findAll();
    }



    private final QrMessageProducer qrMessageProducer = new QrMessageProducer();

    @UrlMapping(value = "/api/qr/patient", method = "POST")
    @WebApi
    public Map<String, Object> requestQrGenerationApi(int id, HttpServletRequest request) throws Exception {
        ApiSecurityUtil.checkApiAccess(request);

        Patient patient = patientService.findById(id);
        if (patient == null) {
            Map<String, Object> err = new LinkedHashMap<>();
            err.put("status", "ERROR");
            err.put("message", "Patient introuvable : #" + id);
            return err;
        }

        qrMessageProducer.publishPatientQrRequest(patient.getId(), patient.getNom(), patient.getPrenom());

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("status", "QUEUED");
        res.put("queue", "qr.patient.queue");
        res.put("patientId", patient.getId());
        res.put("qrUrl", "http://localhost:8000/id/patient/" + patient.getId());
        return res;
    }

    @Get("/api/qr/patient")
    @WebApi
    public Map<String, Object> getQrStatusApi(int id, HttpServletRequest request) {
        ApiSecurityUtil.checkApiAccess(request);

        Path qrPath = QrCodeManager.getQrCodePath(id);
        boolean exists = Files.exists(qrPath);

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("patientId", id);
        res.put("exists", exists);
        res.put("filePath", qrPath.toString());
        res.put("qrUrl", "http://localhost:8000/id/patient/" + id);
        return res;
    }

    @Get("/api/qr/logs")
    @WebApi
    public Map<String, Object> getQrLogsApi(HttpServletRequest request) throws Exception {
        ApiSecurityUtil.checkApiAccess(request);

        Path logPath = Paths.get("/home/andrianandrainy/temp/qrcode-data/qr-consumer.log");
        List<String> lines = Files.exists(logPath)
                ? Files.readAllLines(logPath)
                : Collections.emptyList();

        int fromIndex = Math.max(0, lines.size() - 50);
        List<String> recentLines = lines.subList(fromIndex, lines.size());

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("logFile", logPath.toString());
        res.put("count", recentLines.size());
        res.put("logs", recentLines);
        return res;
    }

    @Get("/qr-console")
    @Auth(key = "userRole", value = { "admin", "medecin" })
    public ModelView showQrConsole() throws Exception {
        Path logPath = Paths.get("/home/andrianandrainy/temp/qrcode-data/qr-consumer.log");
        List<String> lines = Files.exists(logPath)
                ? Files.readAllLines(logPath)
                : Collections.emptyList();
        int fromIndex = Math.max(0, lines.size() - 30);

        ModelView mv = new ModelView("qr-console.jsp");
        mv.addItem("patients", patientService.findAll());
        mv.addItem("logs", lines.subList(fromIndex, lines.size()));
        return mv;
    }

    @UrlMapping(value = "/qr-console/send", method = "POST")
    @Auth(key = "userRole", value = { "admin", "medecin" })
    public ModelView sendQrFromWeb(int patientId) throws Exception {
        Patient patient = patientService.findById(patientId);
        ModelView mv = new ModelView("qr-console.jsp");

        if (patient != null) {
            qrMessageProducer.publishPatientQrRequest(patient.getId(), patient.getNom(), patient.getPrenom());
            mv.addItem("message", "Message envoyé dans RabbitMQ (qr.patient.queue) pour le patient #" + patientId + ".");
        } else {
            mv.addItem("erreur", "Patient #" + patientId + " introuvable.");
        }

        Path logPath = Paths.get("/home/andrianandrainy/temp/qrcode-data/qr-consumer.log");
        List<String> lines = Files.exists(logPath)
                ? Files.readAllLines(logPath)
                : Collections.emptyList();
        int fromIndex = Math.max(0, lines.size() - 30);

        mv.addItem("patients", patientService.findAll());
        mv.addItem("logs", lines.subList(fromIndex, lines.size()));
        return mv;
    }
}