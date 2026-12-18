# Running the services

Copy the development environment template before running Compose:

```sh
cp .env.example .env
```

The template contains development-only credentials. Docker Compose reads `.env`
automatically; variables already set in your shell take precedence. Keep `.env`
untracked and use appropriate credentials outside local development.

Run both services and databases in containers:

```sh
docker compose up -d --build
```

To run the services locally instead, start only the databases with
`docker compose up -d resource-db song-db`, then run each service from your IDE
or Maven. The default local settings use database ports 5433 and 5434 and song
service port 8081.
