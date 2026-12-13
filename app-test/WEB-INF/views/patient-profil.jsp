<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <title>Profil Patient</title>
</head>
<body>
    <h1>Mon Profil</h1>
    <p>Nom complet : ${patient.nom} ${patient.prenom}</p>
    <p>Âge : ${patient.age}</p>
    <p>Téléphone : ${patient.telephone}</p>
    <p>Rôle : ${patient.role.libelle}</p>
    <p><a href="${pageContext.request.contextPath}/patient-logout">Déconnexion</a></p>
    <p>
    QR Code :
    <a href="${pageContext.request.contextPath}/patient-dossier?id=${patient.id}">
        <img src="${qrImage}"
             alt="QR Code Patient #${patient.id}"
             width="120" height="120" />
    </a>
</p>
<p><a href="${pageContext.request.contextPath}/patient-dossier?id=${patient.id}">Ouvrir mon dossier et mon historique médical</a></p>
</body>
</html>