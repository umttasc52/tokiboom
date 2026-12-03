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
Last updated: December 3, 2026

This Privacy Policy explains how TokıBoom ("TokıBoom", "we", "us", or "our") collects, uses, stores, and shares information when you use the TokıBoom mobile game, its account features, reward features, withdrawal features, and related website and support services (together, the "Services").

By using the Services, you acknowledge that your information will be handled as described in this Policy. If you do not agree, please stop using the Services. This Policy should be read together with any notices shown in the application or when you use a particular feature.

1. Information We Collect

1.1. Information you provide
When you create an account, we collect:
- Your name.
- Your email address.
- Your password, which is processed to authenticate you and stored on our server as a password hash rather than as plain text.

When you submit a withdrawal or payout request, we collect the payout method and the payout details you enter, together with the points amount and request status. Only enter information that is necessary for the selected payout method. Do not enter your account password, government identification number, full payment-card details, or other sensitive information unless a specific lawful requirement is clearly presented.

When you contact us, we receive the information you choose to include in your message, such as your email address and the contents of your request.

1.2. Device and technical information
During registration, the application sends the device manufacturer and model that are made available by the Android operating system. The application and our servers may also process technical information needed to operate, secure, troubleshoot, and support the Services, including:
- Android operating-system version and application version.
- Network and connection information, including IP address as it is made available to our hosting and security systems.
- API request, response, and security-event information.
- Application error and crash diagnostics, which may include the affected application area, endpoint path, HTTP status, exception type and message, stack trace, Android version, and application version.

The application may store diagnostic entries temporarily on the device and send queued diagnostic reports to our server. Diagnostic reports are used to investigate technical problems and improve reliability. Please do not include passwords, access tokens, or other secrets in messages sent to support.

1.3. Game, account, and transaction information
To operate the game and account features, we process information such as:
- Account identifier and account status.
- Game level, achievements, points balance, and game progress.
- Reward attempts, reward claims, rewarded-ad verification references, and daily game-life usage.
- Withdrawal requests, payout method and submitted payout details, points debited, and request status.
- Account-related notifications and records needed to prevent duplicate, fraudulent, or unauthorized transactions.

1.4. Advertising information
TokıBoom uses Google Mobile Ads (AdMob) to request and display banner, interstitial, and rewarded advertisements. When the advertising SDK operates, Google and its advertising partners may automatically process information such as advertising identifiers, IP address, device and software information, app interactions, ad impressions, diagnostic information, and information used for fraud prevention, ad delivery, frequency capping, measurement, and (where permitted by applicable settings and law) advertising personalization.

The exact information processed may depend on your device settings, Google services, the ad request, and applicable consent or privacy choices. TokıBoom does not directly receive every data item that Google may process through its advertising SDK.

2. How We Use Information

We use information for the following purposes:
- Create and manage user accounts and authenticate sign-ins.
- Store game progress, levels, achievements, points, and game-life balances.
- Validate game rewards and rewarded-ad callbacks and prevent duplicate or fraudulent reward claims.
- Receive, review, and process withdrawal requests.
- Maintain account history, transaction integrity, security records, and administrative audit trails.
- Detect, prevent, and investigate abuse, suspicious activity, unauthorized access, and technical attacks.
- Diagnose crashes, troubleshoot errors, maintain the Services, and improve application stability.
- Request and display advertisements and support advertising measurement and fraud prevention through Google Mobile Ads.
- Respond to support requests and communicate service-related information.
- Comply with applicable laws, lawful requests, and enforceable legal obligations.

3. Legal Bases and Your Choices

Where data-protection law requires a legal basis, we process information as necessary to provide the Services you request and perform our agreement with you; to pursue legitimate interests such as account security, fraud prevention, service maintenance, and transaction integrity; to comply with legal obligations; and, where required, on the basis of your consent.

You may choose not to provide information requested for account creation or a particular feature. However, the relevant feature may not work without that information. You can manage or reset your device's advertising settings using the controls provided by Android and Google. Where a consent or privacy-choice prompt is presented by Google or the application, you can use that prompt to make or change the available choices.

4. How We Share Information

We do not sell your personal information for money. We may share or make information available only as reasonably necessary in the following circumstances:
- Hosting and infrastructure providers: our website, API, and database are hosted by service providers that support the operation and security of the Services.
- Google and advertising partners: Google processes information through the AdMob SDK to provide advertising, measurement, and related services under Google's applicable terms and privacy practices.
- Service and security providers: providers that help us protect, maintain, troubleshoot, or support the Services may process limited information on our behalf.
- Legal and safety reasons: we may disclose information where required by law, valid legal process, or a competent authority, or where reasonably necessary to protect users, the public, our rights, or the integrity of the Services.
- Business changes: information may be transferred as part of a merger, restructuring, or transfer of the Services, subject to appropriate safeguards and applicable law.

We do not control the independent privacy practices of third-party services. Please review their policies before using their services.

5. Google Mobile Ads and Third-Party Services

The application includes the Google Mobile Ads SDK and uses AdMob for banner, interstitial, and rewarded ads. Google may use information collected through the SDK in accordance with Google's own policies and your available Google/device settings. Google's Privacy Policy is available at:
https://policies.google.com/privacy

The application also communicates with TokıBoom's website and API over HTTPS to provide account, game, wallet, and support functionality. The application does not request Android location permissions in its current manifest. This means TokıBoom does not request precise or approximate device location through Android location permissions in the current application version. This statement does not prevent network providers, Google, or other third parties from inferring approximate location from an IP address where their services and policies permit it.

6. Data Storage, Security, and Retention

Account and game information is stored on the servers and database used to operate the Services. We use technical and organizational measures intended to protect information, including HTTPS for application-to-server communications, password hashing on the server, access controls, and security checks. The application stores session credentials using Android's secure storage facilities where available. No method of transmission, software, or electronic storage is completely secure, and we cannot guarantee absolute security.

We retain information only for as long as reasonably necessary for the purposes described in this Policy, including providing the Services, maintaining account and transaction integrity, resolving disputes, preventing fraud, and meeting legal obligations. Retention periods may differ depending on the type of information and the reason it is held. Diagnostic and security logs are retained for operational and security purposes and may be removed or rotated as part of maintenance.

Some transaction, accounting, fraud-prevention, or audit records may need to be retained after an account is deleted, for example to document a completed or disputed transaction or comply with legal obligations. Where continued retention is necessary, we seek to limit the retained information to what is required and restrict its use to those purposes.

7. Account Deletion and Your Privacy Rights

You can request deletion of your TokıBoom account from the application's About section using the Delete Account feature. The deletion request requires account authentication. An account with a pending withdrawal request cannot be deleted through the in-app process until that request has been resolved; contact us if you need assistance.

When an eligible deletion request is completed, the account record is deleted and active server sessions are revoked. Certain transaction, accounting, security, fraud-prevention, and deletion-audit records may remain where necessary for the purposes described in this Policy or where required by law. Information retained for these limited purposes is not kept to continue providing the deleted account's normal services.

Depending on your location and applicable law, you may have rights to request access to, correction of, deletion of, or restriction of certain personal information, to object to certain processing, or to withdraw consent where processing is based on consent. You may exercise applicable rights by contacting us at umttasc@gmail.com. We may need to verify your identity before acting on a request. Some requests may be limited where we have a legal obligation or another lawful reason to retain information.

8. Children's Privacy

The Services are not specifically designed for children and we do not knowingly seek to collect personal information from children in violation of applicable law. If you are a parent or legal guardian and believe that a child has provided personal information to us inappropriately, contact us at umttasc@gmail.com. We will review the request and take appropriate steps as required by applicable law.

9. International Data Processing

Our hosting, infrastructure, and advertising providers may process information in countries other than the country where you live. Where required by applicable law, appropriate safeguards will be used for international transfers of personal information.

10. Changes to This Privacy Policy

We may update this Policy to reflect changes to the application, Services, our data practices, or applicable legal requirements. The updated version will be published on this page with a revised "Last updated" date. If a change materially affects how information is processed, we will provide additional notice where required by law.

11. Contact Us

For privacy questions, data-rights requests, or concerns about this Policy, contact:

TokıBoom
Email: umttasc@gmail.com

Please do not send passwords, access tokens, or other account secrets in your message.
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
