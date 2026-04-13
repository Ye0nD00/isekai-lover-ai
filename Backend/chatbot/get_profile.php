<?php
header('Content-Type: application/json; charset=UTF-8');
mysqli_report(MYSQLI_REPORT_ERROR | MYSQLI_REPORT_STRICT);

$host = '';
$user = '';
$pass = '';
$db   = 'chatbot';

$res = ['ok' => false];

try {
    $conn = new mysqli($host, $user, $pass, $db);
    $conn->set_charset('utf8mb4');

    $sql = "SELECT name, avatar_uri, updated_at FROM my_profile LIMIT 1";
    $result = $conn->query($sql);
    $row = $result->fetch_assoc();

    $res['ok'] = true;
    $res['profile'] = $row ?: null;

} catch (Throwable $e) {
    $res['error'] = $e->getMessage();
}

echo json_encode($res, JSON_UNESCAPED_UNICODE);
