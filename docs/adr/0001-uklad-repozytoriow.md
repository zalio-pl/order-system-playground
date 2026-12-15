# ADR-0001. Układ repozytoriów

- **Status:** przyjęta (scenariusz D), 2026-12-15
- **Data:** 2026-12-14

## Kontekst

System zamówień ma backend (Spring Boot) i frontend (React). Backend startuje jako modularny monolit z modułami Order, Inventory, Payment i Notification. W etapie 6 dzielimy go na serwisy, a w etapie 7 dochodzi Kubernetes.

**Prawo Conwaya:** system odwzorowuje strukturę komunikacji organizacji, która go buduje. Granice repozytoriów, pipeline'ów i wdrożeń zwykle pokrywają się z granicami zespołów. Działa to też w drugą stronę (odwrotny manewr Conwaya): jeśli chcesz mieć niezależne serwisy, najpierw tworzysz niezależne zespoły, które są ich właścicielami. Repo podzielone szybciej niż zespół daje koszt koordynacji bez zysku z autonomii.

**Nasza sytuacja:**
- Faktyczny zespół to jedna osoba, która robi fullstack.
- Projekt ma też pokazać na rozmowie, jak system wyglądałby przy kilku zespołach. To jest zespół, który symulujemy, a nie ten, który mamy.
- Kontrakt API (OpenAPI) łączy BE i FE. FE generuje z niego typy.
- Repo `nauka-ja` jest prywatne i zawiera notatki do nauki. Kod projektu ma być do pokazania.

## Scenariusze

### A. Monorepo: `backend/`, `frontend/`, `contracts/`, `deploy/`
- **Odpowiada zespołowi:** jeden zespół, który dowozi pionowe funkcje (stream-aligned w Team Topologies).
- **Plusy:**
  - zmiana kontraktu, BE i FE wchodzi jednym commitem i jednym PR-em;
  - jeden `docker compose up` dla całości;
  - jedno miejsce na ADR-y i diagramy.
- **Minusy:**
  - CI musi filtrować ścieżki, żeby zmiana w FE nie budowała BE;
  - łatwiej o niejawne sprzężenia (np. FE czyta pliki z BE);
  - przy wielu zespołach trzeba dodać CODEOWNERS i reguły ochrony.
- **CI/CD:**
  - osobny workflow dla każdego katalogu z filtrem `paths`;
  - release przez tag dla całości albo tagi z prefiksem (`backend/v1.2.0`).

### B. Dwa repo: `orders-backend` i `orders-frontend`
- **Odpowiada zespołowi:** osobny zespół backendowy i frontendowy, czyli podział według warstw technicznych.
- **Plusy:**
  - niezależne wersje i cykle wydań;
  - prostsze pipeline'y, bo każde repo ma jeden stos.
- **Minusy:**
  - kontrakt trzeba publikować jako artefakt (np. paczka npm z typami albo plik w releasie) i wersjonować;
  - zmiana funkcji to dwa PR-y w kolejności;
  - lokalne uruchomienie całości wymaga trzeciego miejsca na compose.
- **Uwaga:** podział według warstw to w literaturze antywzorzec dla dowożenia funkcji, bo każda zmiana przechodzi przez dwa zespoły. Na rozmowie warto umieć to powiedzieć.

### C. Repo per serwis (po etapie 6)
- **Odpowiada zespołowi:** zespół na domenę (Orders, Inventory, Payments), każdy z własnym serwisem i wdrożeniem.
- **Plusy:**
  - pełna niezależność wdrożeń;
  - jasna własność.
- **Minusy:**
  - potrzebne testy kontraktowe (Pact albo Spring Cloud Contract), wspólne biblioteki w osobnym repo i spójność wersji;
  - zmiany przekrojowe są drogie;
  - dla jednej osoby to głównie narzut.

### D. Monorepo z granicami gotowymi do wydzielenia (ewolucyjny wariant A)
- Startujemy jak A.
- Każdy moduł Spring Modulith i każdy przyszły serwis ma własny katalog, własny build i własny workflow.
- Granice modułów pilnuje test `ApplicationModules.verify()` i ArchUnit.
- W etapie 6 serwisy wydzielamy do podkatalogów tego samego repo. Wydzielenie do osobnych repo (C) zostaje opisaną opcją na sytuację, w której pojawiłyby się osobne zespoły.

## Rekomendacja

**Scenariusz D: jedno nowe, publiczne monorepo** osobne od `nauka-ja`.

- **Zgodne z Conwayem:** jeden zespół, więc jedno repo. Podział na repo udawałby autonomię, której nie ma.
- **Gotowe na zmianę:** granice modułów są wymuszane testami, więc późniejszy podział jest mechaniczny, a nie projektowy.
- **Publiczne repo:**
  - standardowe runnery GitHub Actions nie mają limitu minut;
  - obrazy w GHCR są publiczne;
  - repo można podlinkować w CV.

  Prywatne repo też działa, ale w ramach miesięcznego limitu planu Free. Przed decyzją trzeba sprawdzić aktualną wysokość limitu.
- **Na rozmowę:** umiesz uzasadnić, dlaczego nie B i kiedy przejść na C, czyli przy kilku zespołach z własnym rytmem wydań.

## Decyzja

- **Scenariusz:** D.
- **Widoczność:** repo publiczne.
- **Nazwa:** ma jasno mówić, że to projekt do ćwiczeń, a nie produkcyjny system. Wybrana: `order-system-playground`.

## Konsekwencje (dla D)

- Opis repo na GitHubie i pierwszy akapit README mówią, że to projekt edukacyjny do nauki przed rozmowami, bez wsparcia i nieprzeznaczony do użycia produkcyjnego.
- Struktura startowa: `backend/`, `frontend/`, `contracts/openapi.yaml`, `deploy/` (compose, później Helm), `docs/adr/`.
- ADR-y żyją w repo projektu (`docs/adr/`).
- CI z filtrami ścieżek i release opisane w [ADR-0002](0002-wdrazanie-i-release.md).
