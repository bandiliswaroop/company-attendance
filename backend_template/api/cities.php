<?php
// backend_template/api/cities.php
// FINAL DEFINITIVE VERSION v4 - SUPABASE REST
// Matches Android OwnerDashboardActivity.kt parsing logic

header('Content-Type: application/json');
require_once '../db.php';

$db = new Database();
$method = $_SERVER['REQUEST_METHOD'];

if ($method === 'GET') {
    // 1. Fetch cities
    $cityRes = $db->request("cities?select=id,name,workers(id)", "GET");
    
    // 2. Fetch assistants
    $userRes = $db->request("users?select=id,username,city_id,status&role=eq.assistant", "GET");

    if ($cityRes['status'] == 200) {
        $assistants = $userRes['data'] ?? [];
        $formatted = [];
        
        foreach ($cityRes['data'] as $city) {
            // Find assistant for this city
            $cityUsers = [];
            foreach ($assistants as $asst) {
                if ($asst['city_id'] === $city['id']) {
                    $cityUsers[] = [
                        "id" => $asst['id'],
                        "username" => $asst['username'],
                        "status" => $asst['status'] ?? 'active'
                    ];
                    break; // Only one assistant per city expected
                }
            }

            $formatted[] = [
                "id" => $city['id'],
                "name" => $city['name'],
                "worker_count" => count($city['workers'] ?? []),
                "users" => $cityUsers // Android app expects this array
            ];
        }
        echo json_encode($formatted);
    } else {
        echo json_encode([]);
    }
} elseif ($method === 'POST') {
    $data = json_decode(file_get_contents('php://input'), true);
    if (isset($data['name'])) {
        $db->insert("cities", ["name" => $data['name']]);
        echo json_encode(["status" => "success", "message" => "City created"]);
    }
}
?>
