<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <title>Connexion Patient</title>
</head>
<body>
    <h1>Connexion</h1>
    <% if (request.getAttribute("erreur") != null) { %>
        <p style="color:red;">${erreur}</p>
    <% } %>
    <% if (request.getAttribute("message") != null) { %>
        <p style="color:green;">${message}</p>
    <% } %>

    <form action="${pageContext.request.contextPath}/patient-login" method="post">
        <p><label>Nom d'utilisateur : <input type="text" name="username" required></label></p>
        <p><label>Mot de passe : <input type="password" name="password" required></label></p>
        <button type="submit">Se connecter</button>
    </form>
</body>
</html>