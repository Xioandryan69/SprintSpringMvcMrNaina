<?php
// qr.php

if (!isset($_GET['id']) || !ctype_digit((string) $_GET['id'])) {
    http_response_code(400);
    header('Content-Type: text/plain; charset=UTF-8');
    echo "ID patient invalide.";
    exit;
}

$idPatient = (int) $_GET['id'];
if ($idPatient <= 0) {
    http_response_code(400);
    header('Content-Type: text/plain; charset=UTF-8');
    echo "L'ID patient doit être supérieur à 0.";
    exit;
}

// Dossier racine de stockage (aligné avec QrCodeManager.BASE_DIR)
$baseDir = __DIR__ ?: '/home/andrianandrainy/temp/qrcode-data';
$relativeQrPath = "/patient/{$idPatient}/qrcoxe/exame/{$idPatient}-qrcode.jpeg";
$fullQrPath = $baseDir . $relativeQrPath;

// URL de l'API getAll() dans app-test
$apiUrl = getenv('PATIENT_API_URL') ?: 'http://localhost:8080/app-test/api/patients';

$context = stream_context_create([
    'http' => [
        'method'  => 'GET',
        'timeout' => 8,
        'header'  => "Accept: application/json\r\n"
    ]
]);

// 1. Si le QR code n'existe pas encore, on récupère le patient via getAll() et on génère un vrai QR code JPEG
if (!file_exists($fullQrPath)) {
    $json = @file_get_contents($apiUrl, false, $context);
    if ($json === false) {
        http_response_code(502);
        header('Content-Type: text/plain; charset=UTF-8');
        echo "Impossible de contacter l'API getAll() ({$apiUrl}). Vérifiez que Tomcat et app-test sont démarrés.";
        exit;
    }

    $patients = json_decode($json, true);
    $patientFound = null;

    if (is_array($patients)) {
        foreach ($patients as $p) {
            if (isset($p['id']) && (int) $p['id'] === $idPatient) {
                $patientFound = $p;
                break;
            }
        }
    }

    if (!$patientFound) {
        http_response_code(404);
        header('Content-Type: text/plain; charset=UTF-8');
        echo "Patient #{$idPatient} introuvable dans la réponse de getAll().";
        exit;
    }

    $targetDir = dirname($fullQrPath);
    if (!is_dir($targetDir) && !mkdir($targetDir, 0775, true) && !is_dir($targetDir)) {
        http_response_code(500);
        header('Content-Type: text/plain; charset=UTF-8');
        echo "Impossible de créer le dossier : {$targetDir}";
        exit;
    }

    $nom = trim((string) ($patientFound['nom'] ?? ''));
    $prenom = trim((string) ($patientFound['prenom'] ?? ''));
    $nomComplet = trim($nom . ' ' . $prenom);

    // Contenu encodé dans le QR code : ID + Nom
    $payload = "ID: {$idPatient} | Nom: {$nomComplet}";

    $qrApiUrl = 'https://api.qrserver.com/v1/create-qr-code/?size=300x300&margin=10&ecc=M&format=jpg&data='
        . urlencode($payload);

    $imageBytes = @file_get_contents($qrApiUrl, false, $context);
    if ($imageBytes === false) {
        http_response_code(502);
        header('Content-Type: text/plain; charset=UTF-8');
        echo "Impossible de générer le QR code via le service externe pour le patient #{$idPatient}.";
        exit;
    }

    $saved = false;

    // Vérifie et ré-encode en JPEG propre via GD si disponible
    if (function_exists('imagecreatefromstring') && function_exists('imagejpeg')) {
        $srcImg = @imagecreatefromstring($imageBytes);
        if ($srcImg !== false) {
            $saved = imagejpeg($srcImg, $fullQrPath, 90);
            imagedestroy($srcImg);
        }
    } else {
        $saved = (file_put_contents($fullQrPath, $imageBytes) !== false);
    }

    if (!$saved || !file_exists($fullQrPath) || filesize($fullQrPath) === 0) {
        http_response_code(500);
        header('Content-Type: text/plain; charset=UTF-8');
        echo "Échec de l'enregistrement du QR code JPEG pour le patient #{$idPatient}.";
        exit;
    }
}

// 2. Redirection vers l'image JPEG générée
header('Location: ' . $relativeQrPath, true, 302);
exit;