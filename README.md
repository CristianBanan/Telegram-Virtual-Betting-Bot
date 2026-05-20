# Telegram Virtual Betting Bot

Small Kotlin bot for Telegram where you can check football matches, place fake bets and keep a virtual balance.

It is not trying to be a full sportsbook. The idea was to keep it simple:

- Telegram user becomes the account
- starting balance is virtual
- matches come from football-data.org
- odds are generated inside the app
- bets can be settled later when results are available

## Stack

- Kotlin
- Spring Boot 3
- Spring Data JPA
- Flyway
- Maven
- JDK 17+
- PostgreSQL for the normal setup
- H2 for local dev if Postgres is not installed

## Bot commands

- `/start`
- `/help`
- `/balance`
- `/matches`
- `/bet <matchId> <HOME|DRAW|AWAY> <stake>`
- `/mybets`

Example:

```text
/bet 23 AWAY 20
```

That means: bet 20 virtual euros on the away team in match `23`.

## What is needed

You need these values before running:

- `TELEGRAM_BOT_TOKEN`
- `TELEGRAM_BOT_USERNAME`
- `FOOTBALL_DATA_API_TOKEN`

## Normal run

This uses PostgreSQL.

Expected local DB settings in `application.yml`:

- database: `sportbetting`
- user: `postgres`
- password: `root`
- port: `5432`

Run:

```powershell
cd C:\sportbetting-demo\telegram-bot
mvn spring-boot:run
```

## Local run without PostgreSQL

If PostgreSQL is not installed, run with the `dev` profile. In that mode the project uses a local H2 file database.

PowerShell example:

```powershell
$env:FOOTBALL_DATA_API_TOKEN='your_token_here'
cd C:\sportbetting-demo\telegram-bot
mvn spring-boot:run "-Dspring-boot.run.profiles=dev"
```

## Notes

- If `/matches` says the API is not configured, the bot process was started without `FOOTBALL_DATA_API_TOKEN`.
- The H2 files are created inside the `data` folder.
- This is still a small demo project, so some parts are intentionally straightforward.
