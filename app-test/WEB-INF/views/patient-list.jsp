<%@ page contentType="text/html;charset=UTF-8" language="java" %>
    <%@ page import="java.util.List, com.example.sante.entity.Patient" %>
        <!DOCTYPE html>
        <html>

        <head>
            <meta charset="UTF-8">
            <title>Liste des patients</title>
        </head>

        <body>
            <h1>Liste des patients</h1>
            <% if (request.getAttribute("message") !=null) { %>
                <p style="color:green;">${message}</p>
                <% } %>

                    <table border="1" cellpadding="6">
                        <thead>
                            <tr>
                                <th>ID</th>
                                <th>Nom</th>
                                <th>Prénom</th>
                                <th>Âge</th>
                                <th>Téléphone</th>
                                <th>Username</th>
                                <th>Rôle</th>
                                <th>QR Code</th>
                                <th>Supprimer</th>
                            </tr>
                        </thead>
                        <tbody>
                            <% List<Patient> patients = (List<Patient>) request.getAttribute("patients");
                                    if (patients != null) {
                                    for (Patient p : patients) {
                                    %>
                                    <tr>
                                        <td>
                                            <%= p.getId() %>
                                        </td>
                                        <td>
                                            <%= p.getNom() %>
                                        </td>
                                        <td>
                                            <%= p.getPrenom() %>
                                        </td>
                                        <td>
                                            <%= p.getAge() %>
                                        </td>
                                        <td>
                                            <%= p.getTelephone() %>
                                        </td>
                                        <td>
                                            <%= p.getUsername() %>
                                        </td>
                                        <td>
                                            <%= (p.getRole() !=null ? p.getRole().getLibelle() : "" ) %>
                                        </td>
                                        <td>
                                            <a href="http://localhost:8000/id/patient/<%= p.getId() %>" target="_blank">
                                                <img src="http://localhost:8000/id/patient/<%= p.getId() %>"
                                                    alt="QR Code Patient #<%= p.getId() %>" width="80" height="80" />
                                            </a>
                                        </td>
                                        <td>
                                            <form action="${pageContext.request.contextPath}/patient-delete"
                                                method="post" style="display:inline;"
                                                onsubmit="return confirm('Supprimer le patient #<%= p.getId() %> et son QR code ?');">
                                                <input type="hidden" name="id" value="<%= p.getId() %>">
                                                <button type="submit">Supprimer</button>
                                            </form>
                                        </td>

                                    </tr>
                                    <% } } %>
                        </tbody>
                    </table>

                    <p>
                        <a href="${pageContext.request.contextPath}/patient-form">Ajouter un patient</a> |
                        <a href="${pageContext.request.contextPath}/patient-logout">Déconnexion</a>
                    </p>
        </body>

        </html>