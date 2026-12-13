<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="java.util.List,java.util.Map,com.example.sante.entity.Patient" %>
<%@ include file="medical-functions.jspf" %>
<%
    Patient patient = (Patient) request.getAttribute("patient");
    List<Map<String, Object>> consultations =
            (List<Map<String, Object>>) request.getAttribute("consultations");
    List<Map<String, Object>> parametres =
            (List<Map<String, Object>>) request.getAttribute("parametres");
    List<Map<String, Object>> ordonnances =
            (List<Map<String, Object>>) request.getAttribute("ordonnances");
    String role = String.valueOf(session.getAttribute("userRole"));
    boolean medicalStaff = "admin".equalsIgnoreCase(role) || "medecin".equalsIgnoreCase(role);
%>
<!DOCTYPE html>
<html lang="fr">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Dossier patient — <%= h(patient.getNom()) %></title>
    <%@ include file="medical-style.jspf" %>
</head>
<body>
<header>
    <strong>Mon espace santé</strong>
    <nav>
        <a href="${pageContext.request.contextPath}/qr-scanner">Scanner un QR</a>
        <% if (medicalStaff) { %>
        <a href="${pageContext.request.contextPath}/patients">Patients</a>
        <a href="${pageContext.request.contextPath}/medicaments">Médicaments</a>
        <% } %>
        <a href="${pageContext.request.contextPath}/patient-logout">Déconnexion</a>
    </nav>
</header>
<main>
    <p class="muted">Dossier patient / historique médical</p>
    <h1><%= h(patient.getPrenom()) %> <%= h(patient.getNom()) %></h1>
    <% if (request.getAttribute("message") != null) { %>
    <p class="alert"><%= h(request.getAttribute("message")) %></p>
    <% } %>

    <section class="panel grid">
        <div>
            <h2>Fiche patient</h2>
            <p><strong>Identifiant :</strong> #<%= patient.getId() %></p>
            <p><strong>Âge :</strong> <%= patient.getAge() %> ans</p>
            <p><strong>Téléphone :</strong> <%= h(patient.getTelephone()) %></p>
            <p><strong>Compte :</strong> <%= h(patient.getUsername()) %></p>
        </div>
        <div>
            <h2>QR code du patient</h2>
            <a href="${pageContext.request.contextPath}/patient-dossier?id=<%= patient.getId() %>"
               aria-label="Ouvrir le dossier du patient">
                <img class="qr"
                     src="http://localhost:8000/id/patient/<%= patient.getId() %>"
                     alt="QR code du patient #<%= patient.getId() %>">
            </a>
            <p class="muted">Cliquez sur le QR code pour revenir à cette fiche.</p>
        </div>
    </section>

    <% if (medicalStaff) { %>
    <div class="actions">
        <a class="button" href="${pageContext.request.contextPath}/consultation-new?id=<%= patient.getId() %>">
            Ajouter une consultation
        </a>
        <a class="button secondary" href="${pageContext.request.contextPath}/ordonnance-new?id=<%= patient.getId() %>">
            Créer une ordonnance
        </a>
    </div>
    <% } %>

    <section class="panel">
        <h2>Historique des consultations</h2>
        <% if (consultations == null || consultations.isEmpty()) { %>
        <p class="muted">Aucune consultation enregistrée.</p>
        <% } else { %>
        <div class="table-wrap">
            <table>
                <thead><tr><th>Date</th><th>Motif</th><th>Notes</th></tr></thead>
                <tbody>
                <% for (Map<String, Object> consultation : consultations) { %>
                <tr>
                    <td><%= h(consultation.get("date_consultation")) %></td>
                    <td><%= h(consultation.get("motif")) %></td>
                    <td><%= h(consultation.get("notes")) %></td>
                </tr>
                <% } %>
                </tbody>
            </table>
        </div>
        <% } %>
    </section>

    <section class="panel">
        <h2>Paramètres vitaux</h2>
        <% if (parametres == null || parametres.isEmpty()) { %>
        <p class="muted">Aucun paramètre vital enregistré.</p>
        <% } else { %>
        <div class="table-wrap">
            <table>
                <thead>
                <tr><th>Mesuré le</th><th>Température</th><th>Tension artérielle</th><th>Poids</th><th>Pouls</th></tr>
                </thead>
                <tbody>
                <% for (Map<String, Object> mesure : parametres) { %>
                <tr>
                    <td><%= h(mesure.get("mesure_le")) %></td>
                    <td><%= h(mesure.get("temperature_c")) %> °C</td>
                    <td><%= h(mesure.get("tension_systolique")) %> / <%= h(mesure.get("tension_diastolique")) %> mmHg</td>
                    <td><%= h(mesure.get("poids_kg")) %> kg</td>
                    <td><%= h(mesure.get("pouls_bpm")) %> BPM</td>
                </tr>
                <% } %>
                </tbody>
            </table>
        </div>
        <% } %>
    </section>

    <section class="panel">
        <h2>Ordonnances</h2>
        <% if (ordonnances == null || ordonnances.isEmpty()) { %>
        <p class="muted">Aucune ordonnance enregistrée.</p>
        <% } else { %>
        <% for (Map<String, Object> ordonnance : ordonnances) {
               List<Map<String, Object>> lignes =
                       (List<Map<String, Object>>) ordonnance.get("medicaments"); %>
        <article class="card">
            <h3>Ordonnance du <%= h(ordonnance.get("date_ordonnance")) %></h3>
            <p><strong>Docteur :</strong> <%= h(ordonnance.get("docteur")) %></p>
            <p><strong>Établissement :</strong> <%= h(ordonnance.get("etablissement_medical")) %></p>
            <% if (ordonnance.get("notes") != null) { %>
            <p><%= h(ordonnance.get("notes")) %></p>
            <% } %>
            <div class="table-wrap">
                <table>
                    <thead><tr><th>Médicament</th><th>Posologie</th><th>Quantité</th><th>Durée</th><th>Instructions</th></tr></thead>
                    <tbody>
                    <% for (Map<String, Object> ligne : lignes) { %>
                    <tr>
                        <td><%= h(ligne.get("nom")) %> <%= h(ligne.get("dosage")) %></td>
                        <td><%= h(ligne.get("posologie")) %></td>
                        <td><%= h(ligne.get("quantite_prescrite")) %></td>
                        <td><%= ligne.get("duree_jours") == null ? "—" : h(ligne.get("duree_jours")) + " jours" %></td>
                        <td><%= h(ligne.get("instructions")) %></td>
                    </tr>
                    <% } %>
                    </tbody>
                </table>
            </div>
        </article>
        <% } %>
        <% } %>
    </section>
</main>
</body>
</html>
