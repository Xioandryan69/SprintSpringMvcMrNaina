<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="com.example.sante.entity.Patient" %>
<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <title>Accueil Patient</title>
</head>
<body>
    <h1>Bienvenue ${sessionScope.userConnected}</h1>
    <p>Rôle : <strong>${sessionScope.userRole}</strong></p>
    <ul>
        <li><a href="${pageContext.request.contextPath}/patient-profil">Mon profil</a></li>
        <% String role = String.valueOf(session.getAttribute("userRole"));
           if ("admin".equalsIgnoreCase(role) || "medecin".equalsIgnoreCase(role)) { %>
        <li><a href="${pageContext.request.contextPath}/patients">Liste et dossiers des patients</a></li>
        <li><a href="${pageContext.request.contextPath}/medicaments">Gérer les médicaments</a></li>
        <% } else {
               Patient patient = (Patient) session.getAttribute("patientConnecte");
               if (patient != null) { %>
        <li><a href="${pageContext.request.contextPath}/patient-dossier?id=<%= patient.getId() %>">Ma fiche et mon historique médical</a></li>
        <%   }
           } %>
        <li><a href="${pageContext.request.contextPath}/patient-logout">Se déconnecter</a></li>
    </ul>
</body>
</html>