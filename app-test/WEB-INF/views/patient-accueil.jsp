<%@ page contentType="text/html;charset=UTF-8" language="java" %>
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
        <li><a href="${pageContext.request.contextPath}/patients">Liste des patients (ADMIN / MEDECIN)</a></li>
        <li><a href="${pageContext.request.contextPath}/patient-form">Ajouter un patient (ADMIN / MEDECIN)</a></li>
        <li><a href="${pageContext.request.contextPath}/patient-logout">Se déconnecter</a></li>
    </ul>
</body>
</html>