<?php
// backend_template/config/db.php
// Configuration for Supabase PostgreSQL

$host = 'YOUR_SUPABASE_HOST'; // e.g. 'db.uxrbjupsppaswrkqind.supabase.co'
$port = '5432';
$db   = 'postgres'; // Default for Supabase
$user = 'postgres';
$pass = 'YOUR_DATABASE_PASSWORD'; // The password you set when creating the Supabase project
$charset = 'utf8';

$dsn = "pgsql:host=$host;port=$port;dbname=$db;";

$options = [
    PDO::ATTR_ERRMODE            => PDO::ERRMODE_EXCEPTION,
    PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC,
    PDO::ATTR_EMULATE_PREPARES   => false,
];

try {
     $pdo = new PDO($dsn, $user, $pass, $options);
} catch (\PDOException $e) {
     header('Content-Type: application/json');
     echo json_encode(["status" => "error", "message" => "Connection failed: " . $e->getMessage()]);
     exit;
}
?>
