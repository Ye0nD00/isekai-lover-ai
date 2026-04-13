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

    $avatarUri   = trim($data['avatar_uri'] ?? '');
    $relation    = trim($data['relation'] ?? ''); 
    $job         = trim($data['job'] ?? '');
    $callMe      = trim($data['call_me'] ?? ''); 
    $tones       = json_encode($data['tones'] ?? [], JSON_UNESCAPED_UNICODE);
    $toneDetails = trim($data['tone_details'] ?? '');
    $mbti        = trim($data['mbti'] ?? '');
    $details     = trim($data['details'] ?? '');
    

    $stmt = $conn->prepare("
        INSERT INTO friends (name, avatar_uri, relation, call_me, job, tones, tone_details, mbti, details)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
    ");
    $stmt->bind_param(
        'sssssssss',
         $name, $avatarUri, $relation, $callMe, $job, $tones, $toneDetails, $mbti, $details
    );
    $stmt->execute();

    $res['ok'] = true;
    $res['id'] = $stmt->insert_id;

} catch (Throwable $e) {
    $res['error'] = $e->getMessage();
}

echo json_encode($res, JSON_UNESCAPED_UNICODE);
