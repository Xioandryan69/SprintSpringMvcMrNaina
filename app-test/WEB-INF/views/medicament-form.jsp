<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="java.util.Map" %>
<%@ include file="medical-functions.jspf" %>
<%
    Map<String, Object> medicament = (Map<String, Object>) request.getAttribute("medicament");
    boolean editing = medicament != null && medicament.get("id") != null
            && Integer.parseInt(medicament.get("id").toString()) > 0;
    Object activeValue = medicament == null ? Boolean.TRUE : medicament.get("actif");
    boolean active = truthy(activeValue);
%>
<!DOCTYPE html>
<html lang="fr">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title><%= editing ? "Modifier" : "Ajouter" %> un médicament</title>
    <%@ include file="medical-style.jspf" %>
</head>
<body>
<header>
    <strong>Mon espace santé</strong>
    <nav><a href="${pageContext.request.contextPath}/medicaments">Médicaments</a>
        <a href="${pageContext.request.contextPath}/patients">Patients</a></nav>
</header>
<main>
    <p class="muted">Catalogue de médicaments</p>
    <h1><%= editing ? "Modifier" : "Ajouter" %> un médicament</h1>
    <% if (request.getAttribute("erreur") != null) { %>
    <p class="error"><%= h(request.getAttribute("erreur")) %></p>
    <% } %>
    <section class="panel">
        <form action="${pageContext.request.contextPath}/medicament-save" method="post">
            <input type="hidden" name="id" value="<%= editing ? h(medicament.get("id")) : "0" %>">
            <div class="form-grid">
                <div class="field">
                    <label for="nom">Nom</label>
                    <input id="nom" name="nom" maxlength="150" required value="<%= medicament == null ? "" : h(medicament.get("nom")) %>">
                </div>
                <div class="field">
                    <label for="principeActif">Principe actif</label>
                    <input id="principeActif" name="principeActif" maxlength="150" value="<%= medicament == null ? "" : h(medicament.get("principe_actif")) %>">
                </div>
                <div class="field">
                    <label for="dosage">Dosage (ex. 500 mg)</label>
                    <input id="dosage" name="dosage" maxlength="100" value="<%= medicament == null ? "" : h(medicament.get("dosage")) %>">
                </div>
                <div class="field">
                    <label for="formePharmaceutique">Forme pharmaceutique</label>
                    <input id="formePharmaceutique" name="formePharmaceutique" maxlength="100" placeholder="Comprimé, sirop…" value="<%= medicament == null ? "" : h(medicament.get("forme_pharmaceutique")) %>">
                </div>
                <div class="field">
                    <label for="presentation">Présentation du stock</label>
                    <select id="presentation" name="presentation" required>
                        <option value="PLAQUETTE" <%= medicament != null && "PLAQUETTE".equals(medicament.get("presentation")) ? "selected" : "" %>>Plaquette</option>
                        <option value="UNITE" <%= medicament != null && "UNITE".equals(medicament.get("presentation")) ? "selected" : "" %>>Unité</option>
                    </select>
                </div>
                <div class="field">
                    <label for="quantiteStock">Quantité en stock (plaquettes ou unités)</label>
                    <input id="quantiteStock" name="quantiteStock" type="number" min="0" step="1" required value="<%= medicament == null ? "0" : h(medicament.get("quantite_stock")) %>">
                </div>
                <div class="field">
                    <label><input name="actif" type="checkbox" value="true" <%= active ? "checked" : "" %> style="display:inline;width:auto"> Disponible dans le catalogue</label>
                </div>
            </div>
            <div class="actions">
                <button type="submit">Enregistrer</button>
                <a class="button secondary" href="${pageContext.request.contextPath}/medicaments">Annuler</a>
            </div>
        </form>
    </section>
</main>
</body>
</html>
