# ADR-0004. Wersja Spring Boot i Javy

- **Status:** przyjęta, 2026-12-15; zmieniona 2026-12-16 (Java 27 → 25)
- **Data:** 2026-12-14

## Kontekst

Plan zakłada Javę 21 i Spring Boot 3.x z otwartą opcją Boot 4. Stan na grudzień 2026 według wydań na spring.io (daty końca wsparcia trzeba potwierdzić na stronie wsparcia Spring):
- **Spring Boot 3.5:** OSS support skończył się 30.06.2026. Ostatnia darmowa łatka to 3.5.16.
- **Spring Boot 4.0:** wydany w listopadzie 2025 (Spring Framework 7).
- **Spring Boot 4.1:** wydany w czerwcu 2026.
- **Spring Modulith 2.x:** odpowiada Boot 4 (2.1 wyszedł razem z Boot 4.1).
- **Java:** Java 25 jest LTS od września 2025, a Java 21 to poprzedni LTS. Java 27 (wrzesień 2026) nie jest LTS: darmowe poprawki ma do wydania Javy 28 w marcu 2027. Następny LTS to Java 29, planowana na wrzesień 2027.

## Opcje

### Spring Boot 3.5
- Starszy, sprawdzony stos.
- Bez darmowych łatek bezpieczeństwa, więc nie ma sensu na nowy projekt.

### Spring Boot 4.x (najnowszy GA)
- Aktualne wsparcie OSS i zgodność z Modulith 2.x.
- Daje temat na rozmowę: co się zmieniło w Boot 4 i jak migrować z 3.x.
- Część poradników i odpowiedzi w sieci dotyczy jeszcze 3.x.

### Java 21, 25 czy 27
- **Java 21:** wystarcza na wszystkie tematy z etapów 1 i 5, czyli records, sealed classes, pattern matching i wątki wirtualne.
- **Java 25:** naturalny wybór na nowy projekt. Usuwa pinning wątków wirtualnych na `synchronized` (JEP 491, od Javy 24), co zmienia odpowiedź na pytanie z etapu 5.
- **Java 27:** najnowsze funkcje, ale wymaga przejść na 28 i 29 w trakcie projektu. Narzędzia (Gradle, Jib, obrazy bazowe, PIT) mogą wspierać ją z opóźnieniem.

## Decyzja

- **Spring Boot:** najnowszy GA z linii 4.x w chwili stawiania szkieletu (sprawdzić na start.spring.io).
- **Java:** 25 (LTS). Pierwotnie wybrana była 27; zmiana na 25 z 2026-12-16.

## Konsekwencje

- Planowana aktualizacja: Java 29 LTS po wydaniu (wrzesień 2027). To okazja, żeby przećwiczyć migrację i opowiedzieć o niej na rozmowie.
- Wersja Javy jest ustawiona w jednym miejscu: Gradle toolchain i obraz bazowy w Jib, plus `java-version` w workflowach CI.
- Sprawdzone przy szkielecie na Javie 27 (Spring Boot 4.2.0, Gradle 9.9.4, Temurin 27.0.1): build i testy działały, ale Jib 3.5.6 nie czytał klas Javy 27 i wymagał jawnego `jib.container.mainClass`.
- Sprawdzone po zmianie na 25 (2026-12-16): build, testy i `jibBuildTar` działają, Jib sam wykrywa klasę główną, więc obejście usunięte.
- Funkcji w preview nie używamy w kodzie produkcyjnym projektu.
