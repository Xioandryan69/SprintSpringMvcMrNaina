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
// Astuce : si vous lancez `php -S localhost:8000 -t /home/andrianandrainy/temp/qrcode-data router.php`,
// __DIR__ est déjà /home/andrianandrainy/temp/qrcode-data.
$baseDir = __DIR__ ?: '/home/andrianandrainy/temp/qrcode-data';
$relativeQrPath = "/patient/{$idPatient}/qrcoxe/exame/{$idPatient}-qrcode.jpeg";
$fullQrPath = $baseDir . $relativeQrPath;

// URL de l'API getAll() dans app-test (adaptez le context-path si nécessaire, ex: /app-test/api/patients ou /api/patients)
$apiUrl = getenv('PATIENT_API_URL') ?: 'http://localhost:8080/app-test/api/patients';

// 1. Si le QR code n'existe pas encore, on le crée via l'API getAll()
if (!file_exists($fullQrPath)) {
    $context = stream_context_create([
        'http' => [
            'method'  => 'GET',
            'timeout' => 5,
            'header'  => "Accept: application/json\r\n"
        ]
    ]);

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

    $nom = (string) ($patientFound['nom'] ?? '');
    $prenom = (string) ($patientFound['prenom'] ?? '');
    $username = (string) ($patientFound['username'] ?? '');
    $payload = "PATIENT:{$idPatient}|{$nom} {$prenom}|user={$username}";

    $saved = false;

    // Tentative 1 : génération directe d'une image JPEG locale avec l'extension PHP GD
    if (function_exists('imagecreatetruecolor') && function_exists('imagejpeg')) {
        $width = 300;
        $height = 300;
        $img = imagecreatetruecolor($width, $height);
        $white = imagecolorallocate($img, 255, 255, 255);
        $black = imagecolorallocate($img, 0, 0, 0);

        imagefilledrectangle($img, 0, 0, $width, $height, $white);

        $hash = hash('sha256', $payload, true);
        $gridSize = 21;
        $cellSize = 10;
        $offsetX = 45;
        $offsetY = 25;

        for ($r = 0; $r < $gridSize; $r++) {
            for ($c = 0; $c < $gridSize; $c++) {
                $isFinder =
                    ($r < 7 && $c < 7) ||
                    ($r < 7 && $c >= $gridSize - 7) ||
                    ($r >= $gridSize - 7 && $c < 7);

                $bitIndex = ($r * $gridSize + $c) % (strlen($hash) * 8);
                $bytePos = intdiv($bitIndex, 8);
                $bitPos = $bitIndex % 8;
                $bitSet = ((ord($hash[$bytePos]) >> $bitPos) & 1) === 1;

                if ($isFinder || $bitSet) {
                    imagefilledrectangle(
                        $img,
                        $offsetX + $c * $cellSize,
                        $offsetY + $r * $cellSize,
                        $offsetX + ($c + 1) * $cellSize - 1,
                        $offsetY + ($r + 1) * $cellSize - 1,
                        $black
                    );
                }
            }
        }

        imagestring($img, 4, 15, 252, "PATIENT #{$idPatient}", $black);
        imagestring($img, 2, 15, 272, substr($payload, 0, 42), $black);

        $saved = imagejpeg($img, $fullQrPath, 90);
        imagedestroy($img);
    }

    // Tentative 2 : fallback via service QR externe si GD n'est pas installé
    if (!$saved) {
        $qrUrl = 'https://api.qrserver.com/v1/create-qr-code/?size=300x300&format=jpg&data=' . urlencode($payload);
        $bytes = @file_get_contents($qrUrl, false, $context);
        if ($bytes !== false) {
            $saved = (file_put_contents($fullQrPath, $bytes) !== false);
        }
    }

    if (!$saved || !file_exists($fullQrPath)) {
        http_response_code(500);
        header('Content-Type: text/plain; charset=UTF-8');
        echo "Échec de la génération du QR code JPEG pour le patient #{$idPatient}.";
        exit;
    }
}

// 2. Redirection vers le vrai chemin de l'image JPEG
header('Location: ' . $relativeQrPath, true, 302);
exit;