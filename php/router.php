<?php
$uri = parse_url($_SERVER['REQUEST_URI'], PHP_URL_PATH);

// 1. Si le fichier existe déjà physiquement (ex: /patient/1/qrcoxe/examen/1-qrcode.jpeg), le servir directement
$existingFile = __DIR__ . $uri;
if ($uri !== '/' && file_exists($existingFile) && !is_dir($existingFile)) {
    return false;
}

// 2. Intercepter /id/patient/<id>
if (preg_match('#^/id/patient/([0-9]+)/?$#', $uri, $matches)) {
    $_GET['id'] = $matches[1];
    require __DIR__ . '/qr.php';
    exit;
}

// 3. Sinon, laisser PHP gérer normalement
return false;


//php -S localhost:8000 -t . router.php