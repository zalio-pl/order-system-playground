# order-system-playground

> **Projekt do nauki, nie produkt.** Ćwiczeniowy system zamówień, na którym przygotowuję się do rozmów rekrutacyjnych na stanowisko Java Developer. Kod nie jest wspierany i nie nadaje się do użycia produkcyjnego.

Modularny monolit w Spring Boot 4 (Java 27) z frontendem w React. Decyzje architektoniczne są w [docs/adr](docs/adr/README.md).

## Struktura

| Katalog | Zawartość |
|---------|-----------|
| `backend/` | Spring Boot + Spring Modulith, Gradle (Kotlin DSL) |
| `frontend/` | React + Vite + TypeScript (wkrótce) |
| `contracts/` | kontrakt OpenAPI (od etapu 1) |
| `deploy/` | Helm (od etapu 7) |
| `compose.yaml` | lokalne środowisko |

## Uruchomienie lokalne

Wymagane: Docker. JDK 27 Gradle pobierze sam (toolchain).

```bash
cp .env.example .env          # zmień porty, jeśli 5432 lub 8080 są zajęte
(cd backend && ./gradlew jibDockerBuild)
docker compose up -d
curl localhost:8080/actuator/health
```

Testy backendu (Testcontainers, potrzebny Docker): `cd backend && ./gradlew build`.

## Release

Tag `v<wersja>` buduje obraz backendu (amd64 i arm64), publikuje go w GHCR i tworzy GitHub Release.
