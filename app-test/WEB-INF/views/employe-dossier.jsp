<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="java.util.Map" %>
<%@ include file="medical-functions.jspf" %>
<%
    Map<String, Object> employe = (Map<String, Object>) request.getAttribute("employe");
%>
<!DOCTYPE html>
<html lang="fr">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Fiche employé — <%= h(employe.get("nom")) %></title>
    <%@ include file="medical-style.jspf" %>
</head>
<body>
<header>
    <strong>Fiche employé</strong>
    <nav>
        <a href="${pageContext.request.contextPath}/employe-list">Liste des employés</a>
        <a href="${pageContext.request.contextPath}/qr-scanner">Scanner un QR</a>
    </nav>
</header>
<main>
    <p class="muted">Employé / fiche individuelle</p>
    <h1><%= h(employe.get("prenom")) %> <%= h(employe.get("nom")) %></h1>
    <section class="panel grid">
        <div>
            <h2>Informations</h2>
            <p><strong>Identifiant :</strong> #<%= h(employe.get("id")) %></p>
            <p><strong>Poste :</strong> <%= h(employe.get("poste")) %></p>
            <p><strong>Email :</strong> <%= h(employe.get("email")) %></p>
            <p><strong>Date d'embauche :</strong> <%= h(employe.get("dateEmbauche")) %></p>
            <p><strong>Adresse :</strong> <%= h(employe.get("addresse")) %></p>
        </div>
        <div>
            <h2>QR code</h2>
            <a href="${pageContext.request.contextPath}/employe-dossier?id=<%= h(employe.get("id")) %>"
               aria-label="Ouvrir la fiche de cet employé">
                <img class="qr" src="<%= h(request.getAttribute("qrImage")) %>"
                     alt="QR code de <%= h(employe.get("prenom")) %> <%= h(employe.get("nom")) %>">
            </a>
            <p class="muted">Le scan du QR code ouvre cette fiche.</p>
        </div>
    </section>
</main>
</body>
</html>
