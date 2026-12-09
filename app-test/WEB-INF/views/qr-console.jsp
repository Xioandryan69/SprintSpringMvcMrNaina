<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="java.util.List, com.example.sante.entity.Patient" %>
<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <title>Console QR & RabbitMQ</title>
    <style>
        body { font-family: Arial, sans-serif; margin: 25px; }
        pre { background: #111; color: #0f0; padding: 12px; border-radius: 6px; overflow-x: auto; }
        .msg-ok { color: green; font-weight: bold; }
        .msg-err { color: red; font-weight: bold; }
    </style>
</head>
<body>
    <h1>Console QR Code &amp; RabbitMQ</h1>

    <% if (request.getAttribute("message") != null) { %>
        <p class="msg-ok">${message}</p>
    <% } %>
    <% if (request.getAttribute("erreur") != null) { %>
        <p class="msg-err">${erreur}</p>
    <% } %>

    <form action="${pageContext.request.contextPath}/qr-console/send" method="post">
        <label>Choisir un patient :
            <select name="patientId" required>
                <%
                    List<Patient> patients = (List<Patient>) request.getAttribute("patients");
                    if (patients != null) {
                        for (Patient p : patients) {
                %>
                    <option value="<%= p.getId() %>">#<%= p.getId() %> - <%= p.getNom() %> <%= p.getPrenom() %></option>
                <%
                        }
                    }
                %>
            </select>
        </label>
        <button type="submit">Publier demande QR dans RabbitMQ</button>
    </form>

    <h2>Logs récents du Consumer</h2>
    <pre><%
        List<String> logs = (List<String>) request.getAttribute("logs");
        if (logs != null && !logs.isEmpty()) {
            for (String l : logs) {
                out.println(l);
            }
        } else {
            out.println("Aucun log disponible pour le moment.");
        }
    %></pre>

    <p>
        <a href="${pageContext.request.contextPath}/patients">Liste des patients</a> |
        <a href="${pageContext.request.contextPath}/qr-console">Rafraîchir</a>
    </p>
</body>
</html>