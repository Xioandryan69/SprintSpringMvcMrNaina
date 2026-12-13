<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="com.example.sante.entity.Patient" %>
<%@ include file="medical-functions.jspf" %>
<%
    Patient patient = (Patient) request.getAttribute("patient");
%>
<!DOCTYPE html>
<html lang="fr">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Nouvelle consultation</title>
    <%@ include file="medical-style.jspf" %>
</head>
<body>
<header>
    <strong>Mon espace santé</strong>
    <nav>
        <a href="${pageContext.request.contextPath}/patient-dossier?id=<%= patient.getId() %>">Dossier patient</a>
        <a href="${pageContext.request.contextPath}/patients">Patients</a>
    </nav>
</header>
<main>
    <p class="muted">Patient : <%= h(patient.getPrenom()) %> <%= h(patient.getNom()) %></p>
    <h1>Nouvelle consultation</h1>
    <% if (request.getAttribute("erreur") != null) { %>
    <p class="error"><%= h(request.getAttribute("erreur")) %></p>
    <% } %>
    <section class="panel">
        <form action="${pageContext.request.contextPath}/consultation-save" method="post">
            <input type="hidden" name="patientId" value="<%= patient.getId() %>">
            <div class="form-grid">
                <div class="field">
                    <label for="dateConsultation">Date et heure</label>
                    <input id="dateConsultation" name="dateConsultation" type="datetime-local"
                           value="<%= h(request.getAttribute("dateConsultation")) %>" required>
                </div>
                <div class="field">
                    <label for="motif">Motif de consultation</label>
                    <input id="motif" name="motif" maxlength="255">
                </div>
                <div class="field">
                    <label for="temperature">Température (°C)</label>
                    <input id="temperature" name="temperature" type="number" step="0.1" min="0.1" placeholder="37.0">
                </div>
                <div class="field">
                    <label for="poids">Poids (kg)</label>
                    <input id="poids" name="poids" type="number" step="0.01" min="0.01" placeholder="65.50">
                </div>
                <div class="field">
                    <label for="tensionSystolique">Tension systolique (mmHg)</label>
                    <input id="tensionSystolique" name="tensionSystolique" type="number" min="1">
                </div>
                <div class="field">
                    <label for="tensionDiastolique">Tension diastolique (mmHg)</label>
                    <input id="tensionDiastolique" name="tensionDiastolique" type="number" min="1">
                </div>
                <div class="field">
                    <label for="pouls">Pouls (BPM)</label>
                    <input id="pouls" name="pouls" type="number" min="1">
                </div>
                <div class="field span-2">
                    <label for="notes">Notes médicales</label>
                    <textarea id="notes" name="notes"></textarea>
                </div>
            </div>
            <p class="muted">Renseignez au moins un paramètre vital. Les deux valeurs de tension sont requises ensemble.</p>
            <div class="actions">
                <button type="submit">Enregistrer la consultation</button>
                <a class="button secondary" href="${pageContext.request.contextPath}/patient-dossier?id=<%= patient.getId() %>">Annuler</a>
            </div>
        </form>
    </section>
</main>
</body>
</html>
