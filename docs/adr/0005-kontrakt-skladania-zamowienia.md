# ADR-0005. Kontrakt składania zamówienia

- **Status:** przyjęta, 2026-12-17
- **Data:** 2026-12-17

## Kontekst

Event storming UC-2 i review mockupów zostawiły cztery hotspoty oznaczone „Stage 1”, które trzeba rozstrzygnąć przed kodem `POST /orders`:
- skąd zamówienie bierze ceny i co z ceną, którą klient widział na Checkout (DOM-2);
- czy brak towaru kończy się zamówieniem REJECTED, czy błędem na Checkout (MAG-1);
- jak błąd opisuje pozycje, których dotyczy;
- jak chronić się przed podwójnym złożeniem zamówienia (podwójne kliknięcie, ponowienie po timeoucie sieci).

Rezerwacja towaru jest synchroniczna w ramach `POST /orders` aż do etapu 6, w którym stanie się asynchroniczna (UC-7).

## Opcje

### Ceny
- **Klient wysyła oczekiwaną cenę każdej pozycji:** backend wykrywa zmianę i mówi, której pozycji dotyczy.
- **Klient nie wysyła ceny:** prościej, ale klient może zapłacić więcej, niż widział.
- **Klient wysyła oczekiwaną sumę:** mniej danych, ale błąd nie wskazuje pozycji.

### Brak towaru
- **Zamówienie w REJECTED:** zgodne z MAG-1 i mockupem „Order details – rejected”. Kontrakt nie zmieni się, gdy rezerwacja stanie się asynchroniczna.
- **Błąd 409 bez zamówienia:** prostsze teraz, ale niezgodne z MAG-1, a w etapie 6 kontrakt musiałby się zmienić.

### Opis problemu z pozycją
- **Wspólny typ dla zmiany ceny i braku towaru:** frontend obsługuje jeden kształt.
- **Osobne typy:** precyzyjniejsze, ale dwa kształty po stronie klienta.

### Idempotencja
- **Wymagany `Idempotency-Key`**, **opcjonalny** albo **brak** (tylko zablokowany przycisk we frontendzie).

## Decyzja

- **Ceny:** każda pozycja żądania ma `expectedUnitPrice`. Zamówienie kopiuje cenę z Inventory w chwili złożenia (DOM-2). Gdy choć jedna cena różni się od oczekiwanej, odpowiedź to 409 `ProblemDetail` (`type: /problems/price-changed`), a zamówienie nie powstaje.
- **Brak towaru:** zamówienie powstaje w REJECTED (201 z `Location`) i nic nie jest zarezerwowane (MAG-1). Zamówienie trzyma listę brakujących pozycji, żeby po „Back to cart” koszyk mógł je wskazać.
- **Problem z pozycją:** wspólny typ `LineIssue`: `productId`, `reason` (`PRICE_CHANGED` | `OUT_OF_STOCK`), `expectedUnitPrice` i `currentUnitPrice` albo `requestedQuantity` i `availableQuantity`. W 409 jest w rozszerzeniu `issues`, w zamówieniu REJECTED w polu `rejectedLines`.
- **Pozostałe błędy:** walidacja żądania (WAL-1–WAL-4) daje 400 z listą pól, nieznany produkt daje 422.
- **Idempotencja:** nagłówek `Idempotency-Key` jest wymagany, a bez niego odpowiedź to 400. Klucz jest zapisany w zamówieniu z unikalnym indeksem. Ten sam klucz z tą samą treścią zwraca istniejące zamówienie, z inną treścią daje 422. Po 409 zamówienie nie powstaje, więc ponowienie z tym samym kluczem jest liczone od nowa.

## Konsekwencje

- Frontend (etap 3) generuje UUID klucza przy wejściu na Checkout, wysyła ceny z koszyka i potrzebuje wariantu koszyka z zaznaczonymi brakującymi pozycjami. Takiego wariantu nie ma jeszcze w mockupach.
- Zamówienie REJECTED zostaje w bazie i liczy się do historii klienta (UC-4).
- Ceny są porównywane przez `Money.compareTo`, nie `equals`, bo `BigDecimal` rozróżnia skalę.
- Tę samą treść żądania rozpoznajemy po skrócie znormalizowanego żądania zapisanym przy kluczu.
