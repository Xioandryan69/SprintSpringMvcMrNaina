<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ include file="medical-functions.jspf" %>
<!DOCTYPE html>
<html lang="fr">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Accès indisponible</title>
    <%@ include file="medical-style.jspf" %>
</head>
<body>
<header>
    <strong>Santé — espace patient</strong>
    <nav><a href="${pageContext.request.contextPath}/patients">Patients</a>
        <a href="${pageContext.request.contextPath}/patient-logout">Déconnexion</a></nav>
</header>
<main>
    <section class="panel">
        <h1>Page indisponible</h1>
        <p class="error"><%= h(request.getAttribute("erreur")) %></p>
        <a class="button secondary" href="${pageContext.request.contextPath}/patients">Retour aux patients</a>
    </section>
</main>
</body>
</html>
