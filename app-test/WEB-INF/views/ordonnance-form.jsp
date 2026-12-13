<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="java.util.List,java.util.Map,com.example.sante.entity.Patient" %>
<%@ include file="medical-functions.jspf" %>
<%
    Patient patient = (Patient) request.getAttribute("patient");
    List<Map<String, Object>> medicaments =
            (List<Map<String, Object>>) request.getAttribute("medicaments");
%>
<!DOCTYPE html>
<html lang="fr">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Nouvelle ordonnance</title>
    <%@ include file="medical-style.jspf" %>
</head>
<body>
<header>
    <strong>Mon espace santé</strong>
    <nav>
        <a href="${pageContext.request.contextPath}/patient-dossier?id=<%= patient.getId() %>">Dossier patient</a>
        <a href="${pageContext.request.contextPath}/medicaments">Médicaments</a>
    </nav>
</header>
<main>
    <p class="muted">Patient : <%= h(patient.getPrenom()) %> <%= h(patient.getNom()) %></p>
    <h1>Nouvelle ordonnance</h1>
    <% if (request.getAttribute("erreur") != null) { %>
    <p class="error"><%= h(request.getAttribute("erreur")) %></p>
    <% } %>
    <% if (medicaments == null || medicaments.isEmpty()) { %>
    <p class="error">Ajoutez d'abord un médicament actif au catalogue.</p>
    <a class="button" href="${pageContext.request.contextPath}/medicament-form">Ajouter un médicament</a>
    <% } else { %>
    <section class="panel">
        <form action="${pageContext.request.contextPath}/ordonnance-save" method="post">
            <input type="hidden" name="patientId" value="<%= patient.getId() %>">
            <div class="form-grid">
                <div class="field">
                    <label for="dateOrdonnance">Date</label>
                    <input id="dateOrdonnance" name="dateOrdonnance" type="date"
                           value="<%= h(request.getAttribute("dateOrdonnance")) %>" required>
                </div>
                <div class="field">
                    <label for="docteur">Docteur</label>
                    <input id="docteur" name="docteur" maxlength="150" required>
                </div>
                <div class="field">
                    <label for="etablissement">Établissement médical</label>
                    <input id="etablissement" name="etablissement" maxlength="200" required>
                </div>
                <div class="field span-2">
                    <label for="notes">Notes</label>
                    <textarea id="notes" name="notes"></textarea>
                </div>
            </div>

            <h2 style="margin-top:24px">Médicaments prescrits</h2>
            <div id="prescription-lines">
                <div class="prescription-line">
                    <div class="form-grid">
                        <div class="field">
                            <label>Médicament</label>
                            <select name="medicamentIds">
                                <option value="">Choisir un médicament</option>
                                <% for (Map<String, Object> medicament : medicaments) {
                                       if (!truthy(medicament.get("actif"))) continue; %>
                                <option value="<%= h(medicament.get("id")) %>">
                                    <%= h(medicament.get("nom")) %> <%= h(medicament.get("dosage")) %>
                                    — <%= "PLAQUETTE".equals(medicament.get("presentation")) ? "Plaquette" : "Unité" %>
                                </option>
                                <% } %>
                            </select>
                        </div>
                        <div class="field">
                            <label>Posologie</label>
                            <input name="posologies" maxlength="1000" placeholder="Ex. 1 comprimé, 3 fois par jour">
                        </div>
                        <div class="field">
                            <label>Quantité prescrite</label>
                            <input name="quantites" type="number" step="0.01" min="0.01">
                        </div>
                        <div class="field">
                            <label>Durée (jours)</label>
                            <input name="durees" type="number" min="1" step="1">
                        </div>
                        <div class="field span-2">
                            <label>Instructions complémentaires</label>
                            <input name="instructions" maxlength="1000" placeholder="Ex. à prendre pendant le repas">
                        </div>
                    </div>
                </div>
            </div>
            <div class="actions">
                <button class="secondary" type="button" id="add-line">Ajouter un médicament</button>
            </div>
            <div class="actions">
                <button type="submit">Enregistrer l'ordonnance</button>
                <a class="button secondary" href="${pageContext.request.contextPath}/patient-dossier?id=<%= patient.getId() %>">Annuler</a>
            </div>
        </form>
    </section>
    <% } %>
</main>
<% if (medicaments != null && !medicaments.isEmpty()) { %>
<script>
    document.getElementById("add-line").addEventListener("click", function () {
        const lines = document.getElementById("prescription-lines");
        const copy = lines.querySelector(".prescription-line").cloneNode(true);
        copy.querySelectorAll("input").forEach(function (input) { input.value = ""; });
        copy.querySelector("select").selectedIndex = 0;
        const remove = document.createElement("button");
        remove.type = "button";
        remove.className = "secondary";
        remove.textContent = "Retirer cette ligne";
        remove.addEventListener("click", function () { copy.remove(); });
        copy.appendChild(remove);
        lines.appendChild(copy);
    });
</script>
<% } %>
</body>
</html>
