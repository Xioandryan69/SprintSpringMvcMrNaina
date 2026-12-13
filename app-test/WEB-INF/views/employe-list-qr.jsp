<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="java.util.List,java.util.Map" %>
<%@ include file="medical-functions.jspf" %>
<%
    List<Map<String, Object>> employes =
            (List<Map<String, Object>>) request.getAttribute("employes");
%>
<!DOCTYPE html>
<html lang="fr">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Liste des employés</title>
    <%@ include file="medical-style.jspf" %>
</head>
<body>
<header>
    <strong>Gestion des employés</strong>
    <nav>
        <a href="${pageContext.request.contextPath}/employe-list">Employés</a>
        <a href="${pageContext.request.contextPath}/qr-scanner">Scanner un QR</a>
        <a href="${pageContext.request.contextPath}/patients">Patients</a>
    </nav>
</header>
<main>
    <p class="muted">Répertoire</p>
    <h1><%= h(request.getAttribute("titre")) %></h1>
    <p><%= h(request.getAttribute("message")) %></p>
    <section class="panel table-wrap">
        <table>
            <thead>
            <tr><th>QR code</th><th>Nom</th><th>Poste</th><th>Email</th><th>Fiche</th></tr>
            </thead>
            <tbody>
            <% if (employes != null && !employes.isEmpty()) {
                   for (Map<String, Object> employe : employes) { %>
            <tr>
                <td>
                    <a href="${pageContext.request.contextPath}/employe-dossier?id=<%= h(employe.get("id")) %>"
                       aria-label="Ouvrir la fiche de <%= h(employe.get("prenom")) %> <%= h(employe.get("nom")) %>">
                        <img class="qr" style="width:76px;height:76px"
                             src="<%= h(employe.get("qrImage")) %>"
                             alt="QR code de <%= h(employe.get("prenom")) %> <%= h(employe.get("nom")) %>">
                    </a>
                </td>
                <td><%= h(employe.get("prenom")) %> <%= h(employe.get("nom")) %></td>
                <td><%= h(employe.get("poste")) %></td>
                <td><%= h(employe.get("email")) %></td>
                <td><a href="${pageContext.request.contextPath}/employe-dossier?id=<%= h(employe.get("id")) %>">Fiche employé</a></td>
            </tr>
            <%   }
               } else { %>
            <tr><td colspan="5" class="muted">Aucun employé trouvé.</td></tr>
            <% } %>
            </tbody>
        </table>
    </section>
</main>
</body>
</html>
