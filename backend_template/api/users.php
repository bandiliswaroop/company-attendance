<?php
// backend_template/api/users.php
// FINAL DEFINITIVE VERSION v5 - SUPABASE REST
// Supports block/unblock and partial updates

header('Content-Type: application/json');
require_once '../db.php';

$db = new Database();
$method = $_SERVER['REQUEST_METHOD'];

switch ($method) {
    case 'GET':
        $endpoint = "users?select=id,username,status,city_id,cities(name)&role=eq.assistant";
        $result = $db->request($endpoint, "GET");

        if ($result['status'] == 200) {
            $formatted = [];
            foreach ($result['data'] as $user) {
                $formatted[] = [
                    "id" => $user['id'],
                    "username" => $user['username'],
                    "status" => $user['status'],
                    "city_id" => $user['city_id'],
                    "city_name" => $user['cities']['name'] ?? 'Unassigned'
                ];
            }
            echo json_encode($formatted);
        } else {
            echo json_encode([]);
        }
        break;

    case 'POST':
        $data = json_decode(file_get_contents('php://input'), true);
        $action = $data['action'] ?? null;
        
        if ($action === 'create') {
            $payload = [
                "username" => $data['username'],
                "password" => $data['password'],
                "city_id" => $data['city_id'],
                "role" => "assistant"
            ];
            $db->insert("users", $payload);
            echo json_encode(["status" => "success", "message" => "Created"]);
        } elseif ($action === 'update' || isset($data['id'])) {
            $id = $data['id'];
            $payload = [];
            
            // Only add fields if they are provided in the request
            if (isset($data['username'])) $payload["username"] = $data['username'];
            if (!empty($data['password'])) $payload["password"] = $data['password'];
            if (isset($data['status'])) $payload["status"] = $data['status'];
            
            if (!empty($payload)) {
                $db->request("users?id=eq.$id", "PATCH", $payload);
            }
            echo json_encode(["status" => "success", "message" => "Updated"]);
        }
        break;

    case 'DELETE':
        $id = $_GET['id'] ?? null;
        if ($id) {
            $db->request("users?id=eq.$id", "DELETE");
            echo json_encode(["status" => "success", "message" => "Deleted"]);
        }
        break;

    default:
        http_response_code(405);
        echo json_encode(["status" => "error", "message" => "Method not allowed"]);
        break;
}
?>
