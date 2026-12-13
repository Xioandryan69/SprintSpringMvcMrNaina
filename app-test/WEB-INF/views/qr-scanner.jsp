<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ include file="medical-functions.jspf" %>
<!DOCTYPE html>
<html lang="fr">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Scanner un QR patient</title>
    <%@ include file="medical-style.jspf" %>
</head>
<body>
<header>
    <strong>Mon espace santé</strong>
    <nav>
        <a href="${pageContext.request.contextPath}/patients">Patients</a>
        <a href="${pageContext.request.contextPath}/employe-list">Employés</a>
        <a href="${pageContext.request.contextPath}/medicaments">Médicaments</a>
        <a href="${pageContext.request.contextPath}/patient-logout">Déconnexion</a>
    </nav>
</header>
<main>
    <p class="muted">Dossier patient</p>
    <h1>Scanner un QR code</h1>
    <section class="panel">
        <h2>Importer un QR code JPEG</h2>
        <% if (request.getAttribute("erreur") != null) { %>
        <p class="error"><%= h(request.getAttribute("erreur")) %></p>
        <% } %>
        <form action="${pageContext.request.contextPath}/qr-scanner/upload"
              method="post" enctype="multipart/form-data">
            <div class="field">
                <label for="qrImage">Image JPEG du QR code patient</label>
                <input id="qrImage" name="qrImage" type="file" accept=".jpg,.jpeg,image/jpeg" required>
            </div>
            <p class="muted">L'image est analysée pour ouvrir le dossier correspondant. Maximum 10 Mo.</p>
            <button type="submit">Analyser et ouvrir le dossier</button>
        </form>
    </section>
    <section class="panel">
        <p>Autorisez la caméra puis présentez le QR code du patient. Vous pouvez aussi saisir son identifiant.</p>
        <div class="actions">
            <button type="button" id="start-camera">Démarrer la caméra</button>
            <button type="button" id="stop-camera" class="secondary" disabled>Arrêter</button>
        </div>
        <video id="camera" autoplay playsinline style="display:none;width:min(100%,520px);border-radius:12px"></video>
        <p id="camera-status" class="muted" role="status">La caméra n'est pas activée.</p>
    </section>
    <section class="panel">
        <h2>Ouvrir par identifiant</h2>
        <form action="${pageContext.request.contextPath}/patient-dossier" method="get" class="form-grid">
            <div class="field">
                <label for="patient-id">Identifiant patient</label>
                <input id="patient-id" name="id" type="number" min="1" step="1" required>
            </div>
            <div class="field" style="align-self:end">
                <button type="submit">Ouvrir le dossier</button>
            </div>
        </form>
    </section>
</main>
<script>
    const video = document.getElementById("camera");
    const statusMessage = document.getElementById("camera-status");
    const startButton = document.getElementById("start-camera");
    const stopButton = document.getElementById("stop-camera");
    const dossierBase = "<%= request.getContextPath() %>/patient-dossier?id=";
    let stream;
    let scanning = false;

    function openPatientRecord(rawValue) {
        const value = String(rawValue || "");
        const match = value.match(/(?:\bID\s*:\s*|\bid\s*=\s*)(\d+)/i) || value.match(/^\s*(\d+)\s*$/);
        if (!match || Number(match[1]) < 1) {
            statusMessage.textContent = "QR code non reconnu. Saisissez l'identifiant du patient ci-dessous.";
            return false;
        }
        scanning = false;
        stopCamera();
        const isEmployee = /employe-dossier|employ[eé]\s*:/i.test(value);
        const dossierRoute = isEmployee
            ? "<%= request.getContextPath() %>/employe-dossier?id="
            : dossierBase;
        window.location.assign(dossierRoute + encodeURIComponent(match[1]));
        return true;
    }

    function stopCamera() {
        scanning = false;
        if (stream) {
            stream.getTracks().forEach(function (track) { track.stop(); });
            stream = null;
        }
        video.srcObject = null;
        video.style.display = "none";
        stopButton.disabled = true;
        startButton.disabled = false;
    }

    async function scanFrame(detector) {
        if (!scanning) return;
        try {
            const codes = await detector.detect(video);
            if (codes.length && openPatientRecord(codes[0].rawValue)) return;
        } catch (error) {
            statusMessage.textContent = "Lecture impossible. Ajustez la caméra ou saisissez l'identifiant.";
            stopCamera();
            return;
        }
        if (scanning) window.requestAnimationFrame(function () { scanFrame(detector); });
    }

    startButton.addEventListener("click", async function () {
        if (!("BarcodeDetector" in window)) {
            statusMessage.textContent = "Le scan caméra n'est pas pris en charge par ce navigateur. Saisissez l'identifiant ci-dessous.";
            return;
        }
        if (!navigator.mediaDevices || !navigator.mediaDevices.getUserMedia) {
            statusMessage.textContent = "Caméra indisponible. Utilisez une connexion sécurisée ou saisissez l'identifiant.";
            return;
        }
        try {
            const detector = new BarcodeDetector({ formats: ["qr_code"] });
            stream = await navigator.mediaDevices.getUserMedia({ video: { facingMode: "environment" } });
            video.srcObject = stream;
            video.style.display = "block";
            await video.play();
            scanning = true;
            startButton.disabled = true;
            stopButton.disabled = false;
            statusMessage.textContent = "Pointez la caméra vers le QR code.";
            scanFrame(detector);
        } catch (error) {
            statusMessage.textContent = "Impossible d'accéder à la caméra. Vérifiez l'autorisation ou saisissez l'identifiant.";
            stopCamera();
        }
    });

    stopButton.addEventListener("click", stopCamera);
</script>
</body>
</html>
