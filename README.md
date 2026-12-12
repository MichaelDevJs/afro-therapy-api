# XFRORAVE API

Public API and database for the XFRORAVE website. Waitlist signups, contact enquiries and programme applications are stored in MySQL. The admin desk previews those records.

## Requirements

- Java 21
- Maven 3.9+
- Docker, for the local MySQL database

## Database

From this folder:

```bash
docker compose up -d
```

That starts MySQL 8.4 on port **3307**, so it does not take over a MySQL already using 3306.

MySQL Workbench 8.0 connection:

| Field | Value |
| --- | --- |
| Hostname | `127.0.0.1` |
| Port | `3307` |
| Username | `afrotherapy` |
| Password | `afrotherapy_local` |
| Default schema | `afrotherapy` |

Root password, if you need it: `afrotherapy_root`.

Tables are created when the API starts: `waitlist_signups`, `waitlist_interests`, `contact_messages`, `programme_applications`, `application_communities`, `playlists`, `playlist_artists`, `dj_sessions`, `session_communities`, `talent_profiles`.

## Run the API

```bash
mvn spring-boot:run
```

The API listens on `http://localhost:8080`. These defaults match the Docker database. Override them only if you change the container:

```text
DB_URL=jdbc:mysql://localhost:3307/afrotherapy?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Europe/Berlin&characterEncoding=utf8
DB_USERNAME=afrotherapy
DB_PASSWORD=afrotherapy_local
ADMIN_PASSWORD=local-desk
```

Open the desk at http://localhost:3000/admin and sign in with `local-desk`.

Check the API with:

```bash
curl http://localhost:8080/api/v1/health
```

## Endpoints

- `GET /api/v1/health`
- `POST /api/v1/waitlist`
- `POST /api/v1/waitlist/confirm`
- `POST /api/v1/waitlist/unsubscribe`
- `POST /api/v1/contact`
- `POST /api/v1/applications`
- `POST /api/v1/admin/login`
- `GET /api/v1/admin/overview`
- `GET /api/v1/admin/waitlist`
- `GET /api/v1/admin/contacts`
- `GET /api/v1/admin/applications`
- `GET /api/v1/brands`
- `POST /api/v1/brands/applications`
- `GET /api/v1/admin/brands`
- `POST /api/v1/admin/brands`
- `PATCH /api/v1/admin/brands/{id}`
- `POST /api/v1/admin/brands/{id}/assets`
- `DELETE /api/v1/admin/brands/{id}/assets/{assetId}`
- `GET /api/v1/admin/brands/export`
- `GET /api/v1/music/playlists`
- `GET /api/v1/music/sessions`
- `GET /api/v1/music/communities/{communityId}`
- `GET /api/v1/admin/music/playlists`
- `POST /api/v1/admin/music/playlists`
- `PUT /api/v1/admin/music/playlists/{id}`
- `POST /api/v1/admin/music/playlists/{id}/publish`
- `POST /api/v1/admin/music/playlists/{id}/unpublish`
- `POST /api/v1/admin/music/playlists/{id}/archive`
- `POST /api/v1/admin/music/playlists/{id}/restore`
- `GET /api/v1/admin/music/sessions`
- `POST /api/v1/admin/music/sessions`
- `PUT /api/v1/admin/music/sessions/{id}`
- `POST /api/v1/admin/music/sessions/{id}/publish`
- `POST /api/v1/admin/music/sessions/{id}/unpublish`
- `POST /api/v1/admin/music/sessions/{id}/archive`
- `POST /api/v1/admin/music/sessions/{id}/restore`
- `GET /api/v1/admin/music/profiles`
- `POST /api/v1/admin/media`
- `GET /api/v1/media/{file}`

Brand logos, product photographs, playlist covers and session thumbnails are stored under `data/brands` (or `STORAGE_DIR`). Music images go in a `music` folder inside that directory. That folder is gitignored. Audio is not stored. Spotify and YouTube links are entered by hand. There is no Spotify or YouTube API in this version. A DJ session is public only when it is published, the DJ has granted publication, and the music rights are cleared. A published brand is recognition, not a paid sponsorship.

POST routes are rate limited. Responses use `success`, `message`, `data`, `code` and, for validation errors, `errors`.

## Email

Set these only in the environment or in an uncommitted `application-local.properties`. Do not commit passwords or API keys.

SMTP, used for contact mail, application mail and waitlist double opt-in:

```properties
spring.mail.host=smtp.example.com
spring.mail.port=587
spring.mail.username=
spring.mail.password=
spring.mail.properties.mail.smtp.auth=true
spring.mail.properties.mail.smtp.starttls.enable=true
MAIL_FROM=XFRORAVE <info@afro-therapy.com>
PUBLIC_SITE_URL=https://afro-therapy.com
```

Brevo can run the waitlist double opt-in when SMTP is not set. Create a Brevo double opt-in template first, then set:

```properties
BREVO_ENABLED=true
BREVO_API_KEY=
BREVO_LIST_ID=
BREVO_TEMPLATE_ID=
BREVO_REDIRECTION_URL=https://afro-therapy.com
```

Business inboxes:

- `EMAIL_INFO` — info@afro-therapy.com
- `EMAIL_BOOKING` — booking@afro-therapy.com
- `EMAIL_PARTNERSHIPS` — partnerships@afro-therapy.com
- `EMAIL_TALENT` — talent@afro-therapy.com
- `EMAIL_CREATORS` — creators@afro-therapy.com
- `EMAIL_MEDIA` — media@afro-therapy.com

These addresses have to exist with the chosen provider before production. Until mail is configured, valid submissions are still stored locally and the API says so.

## Waitlist

Joining requires an email, city, country and marketing consent. The consent time is stored. A second signup with the same email does not create another active record. Confirmation and unsubscribe links are completed from the website with a button, so inbox scanners do not confirm or cancel a subscription by opening the mail.

## Xfrizon

The Xfrizon backend was reviewed. Its public contact route is `POST /api/v1/support/contact`, which sends Xfrizon support mail. It is not a waitlist or Afro Therapy enquiry service, so this API does not call it and does not use the Xfrizon database. `MailGateway` is the place to connect a future approved subscriber API without changing the controllers.

## Tests

```bash
mvn test
```

## Production

```bash
mvn -DskipTests package
java -jar target/afro-therapy-0.1.0.jar
```

Set `PORT`, `PUBLIC_SITE_URL`, `CORS_ALLOWED_ORIGINS`, `STORAGE_DIR` and the mail variables in the host environment. Do not deploy until the mail provider and the legal pages are ready.
