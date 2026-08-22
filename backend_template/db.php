<?php
// backend_template/db.php
// Definitive version for Supabase REST API

class Database {
    private $url = "https://uxrbjuqpsppaswrkqind.supabase.co/rest/v1/";
    private $apiKey = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6InV4cmJqdXFwc3BwYXN3cmtxaW5kIiwicm9sZSI6ImFub24iLCJpYXQiOjE3NzYxNjA4NzAsImV4cCI6MjA5MTczNjg3MH0.KWJlsyvg_SJrGL2awikmuBu9fjgms7wi49xYjVohmhw";

    public function request($endpoint, $method = 'GET', $data = null) {
        $ch = curl_init($this->url . $endpoint);
        
        $headers = [
            "apikey: " . $this->apiKey,
            "Authorization: Bearer " . $this->apiKey,
            "Content-Type: application/json",
            "Prefer: return=representation"
        ];

        curl_setopt($ch, CURLOPT_RETURNTRANSFER, true);
        curl_setopt($ch, CURLOPT_HTTPHEADER, $headers);
        curl_setopt($ch, CURLOPT_CUSTOMREQUEST, $method);

        if ($data) {
            curl_setopt($ch, CURLOPT_POSTFIELDS, json_encode($data));
        }

        $response = curl_exec($ch);
        $httpCode = curl_getinfo($ch, CURLINFO_HTTP_CODE);
        curl_close($ch);

        return [
            "status" => $httpCode,
            "data" => json_decode($response, true)
        ];
    }

    public function insert($table, $data) {
        return $this->request($table, "POST", $data);
    }

    public function insertBulk($table, $data) {
        return $this->request($table, "POST", $data);
    }

    public function fetchOne($query) {
        if (strpos($query, "SELECT name FROM cities WHERE id = '") !== false) {
            preg_match("/id = '(.*?)'/", $query, $matches);
            $id = $matches[1];
            $res = $this->request("cities?id=eq." . $id . "&select=name");
            return $res['data'][0] ?? null;
        }
        return null;
    }
}
?>
