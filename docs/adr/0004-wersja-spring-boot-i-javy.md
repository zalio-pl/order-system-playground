# ADR-0004. Wersja Spring Boot i Javy

- **Status:** przyjęta, 2026-12-15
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
- **Java:** 27. Chcę pracować na najnowszej wersji i znać zmiany aż do 27. W checkliście jest przegląd nowości z wersji 22–27.

## Konsekwencje

- Planowane aktualizacje: Java 28 w marcu 2027, potem Java 29 LTS. Każda aktualizacja jest okazją, żeby przećwiczyć migrację i opowiedzieć o niej na rozmowie.
- Wersja Javy jest ustawiona w jednym miejscu: Gradle toolchain i obraz bazowy w Jib. Przy szkielecie sprawdzamy, czy Gradle, Spring Boot, Jib i PIT działają z 27. Jeśli coś nie działa, wracamy do 25 i zapisujemy to tutaj.
- Sprawdzone przy szkielecie (Spring Boot 4.2.0, Gradle 9.9.4, Temurin 27.0.1): build i testy działają. Jib 3.5.6 nie czyta klas Javy 27, więc klasa główna jest podana jawnie w `jib.container.mainClass`.
- Funkcji w preview nie używamy w kodzie produkcyjnym projektu.
