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
}