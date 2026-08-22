const fs = require('fs');
const content = fs.readFileSync('c:\\xampp\\htdocs\\attendance\\backend\\config\\mail_settings.php', 'utf8');
const match = content.match(/'password'\s+=>\s+'([^']+)'/);
if (match) {
    const key = match[1];
    console.log("KEY:", key);
    console.log("LENGTH:", key.length);
    console.log("CHAR CODES:", key.split('').map(c => c.charCodeAt(0)).join(','));
}
