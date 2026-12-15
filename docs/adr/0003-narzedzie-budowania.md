# ADR-0003. Narzędzie budowania backendu: Maven czy Gradle

- **Status:** przyjęta, 2026-12-15
- **Data:** 2026-12-14

## Kontekst

Backend to modularny monolit. W etapie 6 dzielimy go na kilka serwisów w jednym repo (ADR-0001, scenariusz D). Potrzebujemy:
- buildu wielomodułowego;
- spójnych wersji zależności;
- Jib do budowy obrazów;
- PIT i generowania kodu z OpenAPI.

Na rozmowie pada pytanie „Maven czy Gradle” i pytanie o zarządzanie wersjami zależności.

## Opcje

### Maven
- **Plusy:**
  - deklaratywny i przewidywalny;
  - dominuje w ofertach i firmach;
  - wsparcie IDE i CI bez niespodzianek.
- **Wersje zależności:** BOM w `dependencyManagement` (Spring Boot parent lub import BOM).
- **Minusy:**
  - wolniejszy przy wielu modułach (brak build cache bez rozszerzeń);
  - własna logika wymaga pluginów.

### Gradle (Kotlin DSL)
- **Plusy:**
  - build cache i inkrementalność;
  - szybszy przy wielu modułach;
  - wspólna konfiguracja przez convention plugins;
  - wersje zależności w version catalog (`libs.versions.toml`).
- **Minusy:**
  - build jest kodem, więc łatwiej o złożoność;
  - zmiany API Gradle między wersjami;
  - dłuższa nauka.

## Decyzja

**Gradle (Kotlin DSL).**
- Mam z nim najwięcej świeżego doświadczenia, więc szybciej dowiozę zielone CI.
- Pokazuje multi-project, convention plugins i version catalog. To dobre tematy na rozmowę o skalowaniu buildu przy podziale na serwisy w etapie 6.
- Maven zostaje opisaną alternatywą. Na rozmowie trzeba umieć porównać BOM i `dependencyManagement` z version catalogiem i platformą Gradle.
