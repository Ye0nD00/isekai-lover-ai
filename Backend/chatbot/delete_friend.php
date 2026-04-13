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
    if (!$data || !isset($data['id'])) throw new Exception('잘못된 요청 데이터');

    $id = (int)$data['id'];

    // 친구 삭제
    $stmt = $conn->prepare("DELETE FROM friends WHERE id = ?");
    $stmt->bind_param('i', $id);
    $stmt->execute();

    // 그 친구의 대화내역도 함께 삭제
    $conn->query("DELETE FROM chat_messages WHERE friend_id = $id");

    $res['ok'] = true;
} catch (Throwable $e) {
    $res['error'] = $e->getMessage();
}

echo json_encode($res, JSON_UNESCAPED_UNICODE);
