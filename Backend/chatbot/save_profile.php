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

    $data = json_decode(file_get_contents('php://input'), true);
    if (!$data) throw new Exception('잘못된 요청 데이터');

    $name = trim($data['name'] ?? '');
    if ($name === '') throw new Exception('이름은 필수입니다.');

    $avatarUri = trim($data['avatar_uri'] ?? '');

    $conn->begin_transaction();

    $conn->query("DELETE FROM my_profile");

    $stmt = $conn->prepare("INSERT INTO my_profile (name, avatar_uri) VALUES (?, ?)");
    $stmt->bind_param('ss', $name, $avatarUri);
    $stmt->execute();

    $conn->commit();

    $res['ok'] = true;

} catch (Throwable $e) {
    if (isset($conn)) { @ $conn->rollback(); }
    $res['error'] = $e->getMessage();
}

echo json_encode($res, JSON_UNESCAPED_UNICODE);
