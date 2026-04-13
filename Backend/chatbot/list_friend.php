<?php
header('Content-Type: application/json; charset=UTF-8');
mysqli_report(MYSQLI_REPORT_ERROR | MYSQLI_REPORT_STRICT);

$host = '';
$user = '';
$pass = '';
$db   = 'chatbot';

$res = ['ok' => false, 'friends' => []];

try {
    $conn = new mysqli($host, $user, $pass, $db);
    $conn->set_charset('utf8mb4');

    $sql = "SELECT id, name, avatar_uri, relation, call_me, job, tones, tone_details, mbti, details, created_at
            FROM friends
            ORDER BY created_at DESC";
    $result = $conn->query($sql);

    while ($row = $result->fetch_assoc()) {
        
        $tones = [];
        if (!empty($row['tones'])) {
            $tmp = json_decode($row['tones'], true);
            if (is_array($tmp)) {
                
                $tones = array_values(array_filter($tmp, function($v){ return is_string($v) && $v !== ''; }));
            }
        }

        
        $safe = function($v) {
            if ($v === null) return null;
           
            if (!is_string($v)) $v = strval($v);
            return $v;
        };

        $res['friends'][] = [
            'id'           => (int)$row['id'],
            'name'         => $safe($row['name']),
            'avatar_uri'   => $safe($row['avatar_uri']),
            'relation'     => $safe($row['relation']),
            'call_me'      => $safe($row['call_me']),
            'job'          => $safe($row['job']),
            'tones'        => $tones,
            'tone_details' => $safe($row['tone_details']),
            'mbti'         => $safe($row['mbti']),
            'details'      => $safe($row['details']),
            'created_at'   => $safe($row['created_at']),
        ];
    }

    $res['ok'] = true;

} catch (Throwable $e) {
    $res['error'] = $e->getMessage();
}


echo json_encode($res, JSON_UNESCAPED_UNICODE | JSON_INVALID_UTF8_SUBSTITUTE);
