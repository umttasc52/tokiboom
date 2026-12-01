<?php
declare(strict_types=1);

/**
 * Shared privacy-policy storage and fallback content.
 * The public page and admin editor use the same source.
 */
function privacy_policy_default_content(): string
{
    return <<<'POLICY'
TokıBoom Privacy Policy

This policy explains how personal data may be processed when you use the TokıBoom mobile application and related web services.

1. Information we process
Account information: your name, email address, and password when you register. Passwords are stored on the server as secure password hashes.
Device information: the device manufacturer and model sent with the registration request.
Game and account activity: your level, points balance, reward attempts, and transaction records.
Withdrawal requests: the selected payout method, details you submit, points amount, and request status. Do not enter passwords or other highly sensitive information in payout fields.
Advertising and technical data: Google Mobile Ads (AdMob) may process device or advertising identifiers and technical or usage data to deliver, measure, and protect advertising services.

2. Why we use this information
We use information to create accounts, authenticate users and protect accounts, maintain game progress and points balances, process rewards and withdrawal requests, prevent abuse, respond to support requests, display and measure ads, and meet legal obligations.

3. Sharing
Account and game data are processed on the server and database hosting the service. Google may process data through the AdMob SDK for advertising services. We may share the minimum necessary information with infrastructure providers, service providers, or public authorities when legally required. We do not intend to sell personal data.

4. Retention and security
We retain data for as long as needed to provide the service and meet applicable legal obligations. Passwords are stored using secure password-hashing mechanisms. HTTPS is used for data transmission where supported. No electronic transmission or storage method can guarantee absolute security.

5. Account deletion and your rights
You can request account deletion from About → Delete Account in the application. You can also contact umttasc@gmail.com to request access to, correction of, or deletion of your information. Data that must be retained by law may not be deleted immediately.

6. Children's privacy
The application is not specifically designed for children. A parent or legal representative who believes a child's information has been processed without authorization may contact us.

7. Third-party services and advertising
The data practices of advertising providers and other third-party services are governed by their own policies. For Google's privacy practices, visit https://policies.google.com/privacy.

8. Changes to this policy
We may update this policy when the application, services, or legal requirements change. The latest version will be published on this page.

9. Contact
For privacy and personal-data questions, contact umttasc@gmail.com.
POLICY;
}

function privacy_policy_ensure_table(PDO $dbh): void
{
    static $ready = false;
    if ($ready) {
        return;
    }

    $dbh->exec(
        'CREATE TABLE IF NOT EXISTS privacy_policy_content (
            id INT NOT NULL PRIMARY KEY,
            content LONGTEXT NOT NULL,
            updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
                ON UPDATE CURRENT_TIMESTAMP
        ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4'
    );

    $ready = true;
}

function privacy_policy_get_record(PDO $dbh, bool $createIfMissing = true): ?object
{
    if ($createIfMissing) {
        privacy_policy_ensure_table($dbh);
    }

    $query = $dbh->prepare(
        'SELECT content, updated_at
         FROM privacy_policy_content
         WHERE id = 1
         LIMIT 1'
    );
    $query->execute();
    $record = $query->fetch(PDO::FETCH_OBJ);

    return $record ?: null;
}

function privacy_policy_save(PDO $dbh, string $content): void
{
    privacy_policy_ensure_table($dbh);

    $query = $dbh->prepare(
        'INSERT INTO privacy_policy_content (id, content)
         VALUES (1, :content)
         ON DUPLICATE KEY UPDATE content = VALUES(content)'
    );
    $query->execute(['content' => $content]);
}
