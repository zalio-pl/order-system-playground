# ADR-0006. Contract-first OpenAPI

- **Status:** przyjęta, 2026-12-17
- **Data:** 2026-12-17

## Kontekst

Plan wymaga REST API zgodnego z kontraktem OpenAPI. W etapie 3 frontend w React ma korzystać z tego samego kontraktu.

## Opcje

### Code-first (springdoc)
- Kontroler i DTO w kodzie, a spec generuje się z kodu.
- Spec to artefakt builda. Jeśli nie jest commitowany, może zniknąć z repo. Jeśli jest, potrzebny jest test, który pilnuje zgodności z kodem.

### Contract-first z generatorem
- `openapi.yaml` w repo jest recenzowany w PR przed kodem.
- openapi-generator tworzy interfejsy kontrolerów i DTO, a kontroler implementuje wygenerowany interfejs.
- Trzeba mapować wygenerowane DTO na model domenowy.

## Decyzja

Contract-first: `backend/src/main/resources/openapi/openapi.yaml` i openapi-generator w Gradle. Generujemy tylko interfejsy (`interfaceOnly`) i DTO jako records do `build/`, bez JsonNullable, i nie commitujemy wyniku. Mapper DTO ↔ domena piszemy ręcznie.

## Konsekwencje

- Mapowanie nie jest kosztem samego contract-first: model domenowy na records i tak nie powinien być DTO API, więc w code-first też mapowalibyśmy z własnych DTO.
- Frontend w etapie 3 generuje klienta TypeScript z tego samego pliku.
- Zgodność generatora ze Spring Boot 4.2 i Jackson 3 trzeba sprawdzić przy konfiguracji builda.
