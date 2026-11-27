<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="java.util.List, com.example.sante.entity.Role" %>
<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <title>Nouveau Patient</title>
</head>
<body>
    <h1>Ajouter un patient</h1>
    <form action="${pageContext.request.contextPath}/patient-save" method="post">
        <p><label>Nom : <input type="text" name="nom" required></label></p>
        <p><label>Prénom : <input type="text" name="prenom" required></label></p>
        <p><label>Âge : <input type="number" min="0" name="age" required></label></p>
        <p><label>Téléphone : <input type="text" name="telephone"></label></p>
        <p><label>Username : <input type="text" name="username" required></label></p>
        <p><label>Password : <input type="password" name="password" required></label></p>
        <p>
            <label>Rôle :
                <select name="role.id">
                    <%
                        List<Role> roles = (List<Role>) request.getAttribute("roles");
                        if (roles != null) {
                            for (Role r : roles) {
                    %>
                        <option value="<%= r.getId() %>"><%= r.getLibelle() %></option>
                    <%
                            }
                        }
                    %>
                </select>
            </label>
        </p>
        <button type="submit">Enregistrer</button>
    </form>
</body>
</html>