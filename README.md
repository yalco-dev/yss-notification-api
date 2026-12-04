# notification-api

Consumes service-store domain events from Kafka and sends emails. Today it handles one event:
**`EmailVerificationRequested`** from auth-service, and emails the six-digit code to the user.

## Flow

```
auth-service ──outbox──> Kafka: auth.email-verification-requested.v1
                                   │
                                   ▼
                     EmailVerificationListener   (parse + validate)
                                   │
                     VerificationEmailHandler
                       1. DeliveryTracker.begin()   dedupe by eventId, skip expired codes
                       2. EmailRenderer + EmailSender   HTML + text email over SMTP
                       3. DeliveryTracker.markSent()
                                   │ on failure
                                   ▼
                     DefaultErrorHandler: retry 1s, 2s, 4s ... 30s (about 1 minute),
                     then auth.email-verification-requested.v1-dlt
```

## Reliability rules

| Situation | What happens |
|---|---|
| Same event delivered twice | Second one is skipped: `email_delivery.event_id` is unique |
| Mail server down | Retried with exponential backoff, then dead-letter topic |
| Malformed event | Not retried, straight to the dead-letter topic |
| Code expired before sending | Not sent, recorded as `EXPIRED` |
| Crash after SMTP accepted, before recording | Redelivered, user gets the same code twice (harmless) |

## Run locally

```bash
docker compose up -d          # notification database (port 5433) + Mailpit
# Kafka must be running on localhost:9092 (auth-service compose or native install)
mvn spring-boot:run           # or run NotificationApiApplication in IntelliJ
```

Register a user through auth-service, then open **http://localhost:8025**: the email is there.

Port 8083. Health: http://localhost:8083/actuator/health

## Configuration

| Variable | Default | Meaning |
|---|---|---|
| `KAFKA_BOOTSTRAP_SERVERS` | `localhost:9092` | Kafka brokers |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | local compose values | Notification database |
| `MAIL_HOST`, `MAIL_PORT` | `localhost`, `1025` | SMTP server (Mailpit locally) |
| `MAIL_USERNAME`, `MAIL_PASSWORD` | empty | SMTP credentials in production |
| `MAIL_SMTP_AUTH`, `MAIL_STARTTLS` | `false` | Set both to `true` for a real provider |
| `MAIL_FROM`, `MAIL_FROM_NAME` | `no-reply@service-store.local` | Sender |
| `MAIL_DEFAULT_LOCALE` | `en` | `bg` for Bulgarian emails |

For production, use a transactional email provider (Amazon SES, Postmark, Brevo, Mailgun...) and set up
SPF, DKIM and DMARC for the sending domain, or verification emails will land in spam.

## Inspecting failures

```bash
# Messages that couldn't be delivered (exception details are in the kafka_dlt-* headers)
kafka-console-consumer.sh --bootstrap-server localhost:9092 \
  --topic auth.email-verification-requested.v1-dlt --from-beginning --property print.headers=true
```

```sql
-- Delivery log (kept 30 days)
SELECT event_id, status, attempts, last_error, created_at FROM email_delivery ORDER BY created_at DESC;
```
