<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="java.util.List,java.util.Map" %>
<%@ include file="medical-functions.jspf" %>
<%
    List<Map<String, Object>> medicaments =
            (List<Map<String, Object>>) request.getAttribute("medicaments");
%>
<!DOCTYPE html>
<html lang="fr">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Gestion des médicaments</title>
    <%@ include file="medical-style.jspf" %>
</head>
<body>
<header>
    <strong>Mon espace santé</strong>
    <nav>
        <a href="${pageContext.request.contextPath}/patients">Patients</a>
        <a href="${pageContext.request.contextPath}/patient-logout">Déconnexion</a>
    </nav>
</header>
<main>
    <p class="muted">Catalogue et stock</p>
    <h1>Gestion des médicaments</h1>
    <% if (request.getAttribute("message") != null) { %>
    <p class="alert"><%= h(request.getAttribute("message")) %></p>
    <% } %>
    <div class="actions">
        <a class="button" href="${pageContext.request.contextPath}/medicament-form">Ajouter un médicament</a>
        <a class="button secondary" href="${pageContext.request.contextPath}/patients">Retour aux patients</a>
    </div>
    <section class="panel table-wrap">
        <table>
            <thead>
            <tr><th>Médicament</th><th>Principe actif</th><th>Dosage / forme</th><th>Présentation</th><th>Stock</th><th>État</th><th></th></tr>
            </thead>
            <tbody>
            <% if (medicaments != null) {
                   for (Map<String, Object> medicament : medicaments) { %>
            <tr>
                <td><strong><%= h(medicament.get("nom")) %></strong></td>
                <td><%= h(medicament.get("principe_actif")) %></td>
                <td><%= h(medicament.get("dosage")) %><br><span class="muted"><%= h(medicament.get("forme_pharmaceutique")) %></span></td>
                <td><%= "PLAQUETTE".equals(medicament.get("presentation")) ? "Plaquette" : "Unité" %></td>
                <td><%= h(medicament.get("quantite_stock")) %> <%= "PLAQUETTE".equals(medicament.get("presentation")) ? "plaquette(s)" : "unité(s)" %></td>
                <td><%= truthy(medicament.get("actif")) ? "Actif" : "Archivé" %></td>
                <td><a href="${pageContext.request.contextPath}/medicament-form?id=<%= h(medicament.get("id")) %>">Modifier</a></td>
            </tr>
            <%   }
               } %>
            <% if (medicaments == null || medicaments.isEmpty()) { %>
            <tr><td colspan="7" class="muted">Aucun médicament dans le catalogue.</td></tr>
            <% } %>
            </tbody>
        </table>
    </section>
</main>
</body>
</html>
