<?php
// backend_template/api/workers.php
// FINAL DEFINITIVE VERSION - SUPABASE REST

header('Content-Type: application/json');
require_once '../db.php';

$db = new Database();
$method = $_SERVER['REQUEST_METHOD'];

if ($method === 'GET') {
    $city_id = $_GET['city_id'] ?? null;
    $endpoint = "workers?select=id,name,phone,city_id,cities(name)";
    
    if ($city_id) {
        $endpoint .= "&city_id=eq.$city_id";
    }
    
    $result = $db->request($endpoint, "GET");

    if ($result['status'] == 200) {
        $formatted = [];
        foreach ($result['data'] as $w) {
            $formatted[] = [
                "id" => $w['id'],
                "name" => $w['name'],
                "phone" => $w['phone'],
                "city_id" => $w['city_id'],
                "city_name" => $w['cities']['name'] ?? 'Unknown'
            ];
        }
        echo json_encode($formatted);
    } else {
        echo json_encode([]);
    }
} elseif ($method === 'POST') {
    $data = json_decode(file_get_contents('php://input'), true);
    $result = $db->insert("workers", [
        "name" => $data['name'],
        "phone" => $data['phone'],
        "city_id" => $data['city_id']
    ]);
    echo json_encode(["status" => "success", "message" => "Worker added"]);
}
?>
