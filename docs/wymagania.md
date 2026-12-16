# Wymagania funkcjonalne

- **Status:** szkic, 2026-12-16. Wymagania etapu doprecyzowujemy na początku każdego etapu.

Domena systemu zamówień w zakresie potrzebnym do etapów 1–6 planu nauki. Wymagania niefunkcjonalne są poza tym dokumentem.

## Aktorzy

| Aktor | Rola | Opis |
|-------|------|------|
| Klient | USER | Rejestruje się sam w Keycloaku. System zna tylko jego identyfikator i e-mail z tokenu. |
| Admin | ADMIN | Zarządza magazynem i realizacją zamówień. |
| System | — | Scheduler timeoutów i symulowana zewnętrzna bramka płatności. |

## Przypadki użycia

### Klient

- **UC-1.** Przegląda produkty z ceną i dostępnością.
- **UC-2.** Składa zamówienie: lista pozycji (produkt, ilość) i adres dostawy. Koszyk istnieje tylko we frontendzie.
- **UC-3.** Płaci za zamówienie, a po nieudanej płatności płaci ponownie.
- **UC-4.** Przegląda listę swoich zamówień z paginacją i filtrami.
- **UC-5.** Ogląda szczegóły zamówienia.
- **UC-6.** Anuluje zamówienie.
- **UC-7.** Śledzi status zamówienia na żywo.
- **UC-8.** Dostaje e-mail przy zmianie statusu na PAID, REJECTED, CANCELLED i SHIPPED.

### Admin

- **UC-9.** Dodaje i edytuje produkty (nazwa, cena).
- **UC-10.** Zmienia stan magazynowy produktu.
- **UC-11.** Przegląda wszystkie zamówienia.
- **UC-12.** Oznacza wysyłkę i doręczenie zamówienia.

### System

- **UC-13.** Anuluje zamówienia nieopłacone w zadanym czasie.

## Model danych na poziomie domeny

- **DOM-1.** Produkt z ceną i stanem magazynowym należy do modułu Inventory. Nie ma osobnego modułu katalogu.
- **DOM-2.** Pozycja zamówienia kopiuje cenę produktu z chwili złożenia zamówienia. Późniejsza zmiana ceny nie zmienia złożonych zamówień.
- **DOM-3.** Adres dostawy jest zapisany w zamówieniu. Nie ma książki adresowej ani profilu klienta.
- **DOM-4.** Powiadomienia to e-maile przechwytywane lokalnie przez Mailpit w docker-compose.

## Cykl życia zamówienia

```
            brak towaru
  PLACED ─────────────────► REJECTED
    │
    │ towar zarezerwowany
    ▼
  AWAITING_PAYMENT ──── anulowanie przez klienta / timeout ───► CANCELLED
    │                                                              ▲
    │ płatność OK                                                  │
    ▼                                                              │
  PAID ───────── anulowanie przed wysyłką (zwrot pieniędzy) ───────┘
    │
    │ admin wysyła
    ▼
  SHIPPED ──► DELIVERED
```

| Status | Znaczenie |
|--------|-----------|
| PLACED | Klient złożył zamówienie, walidacja przeszła. |
| AWAITING_PAYMENT | Towar jest zarezerwowany w Inventory, zamówienie czeka na płatność. |
| PAID | Payment potwierdził płatność. |
| SHIPPED | Admin oznaczył wysyłkę w panelu. Wysyłka jest symulowana, bez przewoźnika. |
| DELIVERED | Admin oznaczył doręczenie. Status końcowy. |
| REJECTED | Zabrakło towaru przy rezerwacji. Status końcowy. |
| CANCELLED | Zamówienie anulowane przez klienta albo po timeoucie. Status końcowy. |

### Reguły

- **ZAM-1.** Płatność to osobny krok po złożeniu zamówienia, nie część żądania składającego zamówienie.
- **ZAM-2.** Zamówienie nieopłacone w zadanym czasie przechodzi automatycznie w CANCELLED, a rezerwacja towaru jest zwalniana.
- **ZAM-3.** Nieudana płatność nie zmienia statusu: zamówienie zostaje w AWAITING_PAYMENT i klient może zapłacić ponownie, dopóki nie minie timeout z ZAM-2. Każda próba płatności ma klucz idempotencji.
- **ZAM-4.** Klient może anulować zamówienie w AWAITING_PAYMENT oraz w PAID, dopóki nie jest SHIPPED. Anulowanie zwalnia rezerwację, a w PAID dodatkowo zleca zwrot pieniędzy.
- **ZAM-5.** Statusy SHIPPED i DELIVERED ustawia admin.
- **ZAM-6.** Jednoczesne zmiany statusu (np. anulowanie przez klienta i wysyłka przez admina, timeout i udana płatność) rozstrzyga blokada optymistyczna: wygrywa pierwsza zatwierdzona zmiana, druga dostaje konflikt.

## Walidacja zamówienia

- **WAL-1.** Zamówienie ma od 1 do 20 pozycji.
- **WAL-2.** Ilość w pozycji wynosi od 1 do 99.
- **WAL-3.** Produkt nie może się powtarzać w jednym zamówieniu.
- **WAL-4.** Adres dostawy jest wymagany.

## Inventory

- **MAG-1.** Rezerwacja obejmuje wszystkie pozycje zamówienia albo żadną. Brak choć jednej pozycji kończy zamówienie w REJECTED.
- **MAG-2.** Produkt ma stan fizyczny i liczbę sztuk zarezerwowanych. Dostępne jest to, co zostaje po odjęciu rezerwacji od stanu fizycznego.
- **MAG-3.** Rezerwacja zwiększa liczbę sztuk zarezerwowanych, anulowanie ją zmniejsza, a SHIPPED zużywa rezerwację i zmniejsza stan fizyczny.
- **MAG-4.** Admin nie może ustawić stanu fizycznego poniżej liczby sztuk zarezerwowanych.
- **MAG-5.** Wyścig o ostatnie sztuki rozstrzyga blokada optymistyczna, więc stan nigdy nie spada poniżej zera.

## Payment

- **PAY-1.** Jedna waluta (PLN). Kwoty to typ `Money` oparty na `BigDecimal`.
- **PAY-2.** Płatność i zwrot zawsze obejmują pełną kwotę zamówienia.
- **PAY-3.** Bramka płatności jest symulowana. Opóźnienie i odsetek błędów ustawia konfiguracja.
- **PAY-4.** Timeout bramki daje płatność o nieznanym wyniku. Wynik wyjaśnia zapytanie do bramki o status, a nie ponowienie płatności.
- **PAY-5.** Każde żądanie do bramki ma klucz idempotencji, więc ponowienie z tym samym kluczem nie pobiera pieniędzy drugi raz.

## Przypisanie do etapów planu nauki

| Etap | Wymagania |
|------|-----------|
| 1. Domena i REST API | Cykl życia jako model domenowy (statusy i przejścia ZAM-1–ZAM-6, bez wykonawców), UC-1 i katalog produktów w pamięci, UC-2, UC-4, UC-5, UC-6, DOM-1–DOM-3, WAL-1–WAL-4, typ `Money` z PAY-1 |
| 2. Persystencja i transakcje | MAG-1–MAG-5, ZAM-6 na bazie (`@Version`), produkty i zamówienia w PostgreSQL |
| 3. Frontend | UC-1, UC-2 z koszykiem we frontendzie, UC-4, UC-5, UC-6 w UI klienta |
| 4. Bezpieczeństwo | Role USER i ADMIN, rejestracja w Keycloaku, UC-9–UC-12 w API i w panelu admina |
| 5. Współbieżność i odporność | UC-3, PAY-2–PAY-5, UC-13 z wyścigiem timeoutu i płatności, zwrot przy ZAM-4 |
| 6. Serwisy i Kafka | Saga z kompensacją (zwolnienie rezerwacji, zwrot), UC-7, UC-8 i DOM-4 (Mailpit) |

## Otwarte pytania

- Zamówienia częściowe: co, gdy dostępna jest tylko część pozycji? Na razie całe zamówienie jest REJECTED.
- Zwroty towaru po doręczeniu.
- Edycja zamówienia po złożeniu.
- Długość timeoutu z ZAM-2.
