# ADR-0002. Wdrażanie i release

- **Status:** przyjęta, 2026-12-15 (FE jako osobny obraz, jedna wersja systemu)
- **Data:** 2026-12-14
- **Zależy od:** [ADR-0001](0001-uklad-repozytoriow.md)

## Kontekst

Docelowo system ma działać na Kubernetesie: Helm na kind w etapie 7, opcjonalnie AWS przez Terraform. Lokalnie i w etapach 0–5 działa przez docker-compose. Na etapie 0 trzeba zdecydować trzy rzeczy, bo od nich zależą szkielet i CI:
- ile artefaktów wdrażamy;
- jak wersjonujemy;
- gdzie trzymamy obrazy.

## Opcje: jak serwujemy frontend

### 1. FE zapisany w jarze backendu
- Vite builduje FE do `static/` w Spring Boot, więc powstaje jeden obraz.
- **Plusy:**
  - jedno wdrożenie;
  - brak CORS.
- **Minusy:**
  - zmiana w FE wymusza release BE;
  - sprzęga cykle wydań;
  - nie pokazuje typowego układu produkcyjnego.

### 2. FE jako osobny obraz (nginx ze statycznymi plikami)
- **Plusy:**
  - niezależne wdrożenia i skalowanie;
  - w etapie 7 FE i BE dostają osobne obiekty Deployment, a ingress kieruje `/api` do BE;
  - typowy układ, o który pytają na rozmowach.
- **Minusy:**
  - dwa obrazy;
  - CORS albo reverse proxy już lokalnie.

### 3. FE na CDN lub w object storage (np. S3 + CloudFront)
- Najtańsze w chmurze.
- Lokalnie i na kind nie ma odpowiednika, więc pasuje dopiero do opcjonalnego etapu z AWS.

## Opcje: wersjonowanie i release

### a. Jedna wersja całego systemu
- Tag `v1.2.0` buduje i publikuje wszystkie obrazy z tą samą wersją.
- Najprościej, ale wydaje też komponenty bez zmian.

### b. Wersja per komponent
- Tagi `backend/v1.2.0` i `frontend/v0.4.0`, każdy z własnym workflow.
- Bliżej scenariusza C z ADR-0001, ale dla jednej osoby to więcej ceremonii.

## Decyzja

- **FE:** opcja 2. W docker-compose działa reverse proxy, czyli nginx z FE przekazuje `/api` do BE. Dzięki temu nie trzeba konfigurować CORS lokalnie, a układ jest taki sam jak w etapie 7 z ingressem.
- **Wersjonowanie:** opcja a na start. Przejście na b opisujemy jako krok przy wydzieleniu serwisów.
- **Pipeline:**
  - PR i `main`:
    - workflow `backend` (filtr `backend/**`, `contracts/**`): build i testy;
    - workflow `frontend` (filtr `frontend/**`, `contracts/**`): lint, testy, build.
  - Tag `v*`:
    - obraz BE przez Jib, obraz FE przez Dockerfile z nginx;
    - oba obrazy publikowane do GHCR z tagiem wersji i SHA;
    - GitHub Release z changelogiem.
  - Deploy w etapie 7: Helm chart w `deploy/helm` z wersją obrazu podaną jako wartość.
- **Gałęzie:** trunk-based development, czyli krótkie gałęzie i PR do `main`. To jest też pytanie z etapu 0.

## Do decyzji

1. Sposób serwowania FE: 1, 2 czy 3.
2. Sposób wersjonowania: a czy b.

## Konsekwencje

- Na etapie 0 workflow wydania może się kończyć na publikacji obrazów. Deploy dochodzi w etapie 7.
- Reverse proxy w compose przesuwa naukę o CORS z etapu 3. Temat trzeba wtedy omówić teoretycznie albo pokazać na `npm run dev` bez proxy.
