# Event storming: klient składa zamówienie (UC-2, happy path)

Szkic z sesji 2026-12-16, doprecyzowywany razem z `wymagania.md` na początku kolejnych etapów.

- **Tablica:** [ES – UC-2 happy path](https://miro.com/app/board/uXjVECcn2XM=/) (Miro). Na tablicy wszystko jest po angielsku, nazwy są takie, jakie będą w kodzie.
- **Poziom:** event storming procesowy według Brandoliniego.
- **Zakres:** od przeglądania katalogu (UC-1) do zamówienia w statusie AWAITING_PAYMENT. Płatność (UC-3) i ścieżki nieszczęśliwe są poza zakresem. Płatność leży na tablicy w osobnej ramce, a ścieżki nieszczęśliwe są tylko hotspotami.

## Przebieg

| # | Element | Typ | Kontekst | Wymagania |
|---|---------|-----|----------|-----------|
| 1 | Customer | aktor | – | UC-1 |
| 2 | Product catalog (cena, dostępność) | widok | Inventory | UC-1, DOM-1 |
| 3 | Add to cart | akcja tylko we frontendzie | – | UC-2 |
| 4 | Cart with summary | widok tylko we frontendzie | – | UC-2 |
| 5 | Place order (pozycje: produkt i ilość, adres dostawy) | komenda | Order | UC-2, DOM-3 |
| 6 | Order | agregat | Order | WAL-1–WAL-4 |
| 7 | `OrderPlaced` | event | Order | status PLACED |
| 8 | Order placed (status PLACED) | widok | Order | UC-5 |
| 9 | Whenever an order is placed, reserve stock | polityka | Inventory | MAG-1 |
| 10 | Reserve stock | komenda | Inventory | MAG-1 |
| 11 | Inventory | agregat | Inventory | MAG-1, MAG-2, MAG-5 |
| 12 | `StockReserved` | event | Inventory | MAG-3 |
| 13 | Whenever stock is reserved, confirm the order | polityka | Order | – |
| 14 | Confirm order | komenda | Order | – |
| 15 | Order | agregat | Order | – |
| 16 | `OrderConfirmed` | event | Order | status AWAITING_PAYMENT |
| 17 | Order details (status, kwota) | widok | Order | UC-5 |
| 18 | Customer, dalej UC-3 | aktor | – | UC-3 |

Koszyk istnieje tylko w przeglądarce, więc kroki 3 i 4 nie mają eventów w backendzie. Domena zaczyna się od komendy Place order.

## Konteksty

- **Order:** przyjęcie zamówienia (kroki 5–8) i jego potwierdzenie (kroki 13–17). Na tablicy to jedna wyspa, połączona nad kontekstem Inventory.
- **Inventory:** katalog (krok 2) i rezerwacja (kroki 9–12). Też jedna wyspa, połączona pod kontekstem Order.
- **Payment:** tylko wstępnie, w ramce UC-3.

Polityki leżą w kontekście, który nasłuchuje eventu, czyli w wariancie choreografii. To pasuje do zdarzeń między modułami w Spring Modulith.

## Reguły agregatów

- **Order przy Place order:** WAL-1–WAL-4, czyli 1–20 pozycji, ilość 1–99, bez powtórzeń produktu, wymagany adres.
- **Inventory przy Reserve stock:**
  - MAG-1: rezerwacja obejmuje wszystkie pozycje albo żadną;
  - MAG-2: dostępne jest to, co zostaje ze stanu po odjęciu rezerwacji;
  - MAG-5: wyścig o ostatnie sztuki rozstrzyga blokada optymistyczna.

## Decyzje z sesji

- Order jest agregatem dla Place order. Dostępności nie sprawdza się przy złożeniu zamówienia, tylko w osobnej komendzie Reserve stock w Inventory po `OrderPlaced`. Wynika to z cyklu życia PLACED → AWAITING_PAYMENT albo REJECTED.
- Eventy to fakty domenowe, a nie statusy encji: `OrderConfirmed`, a nie `OrderAwaitingPayment`. Status AWAITING_PAYMENT jest skutkiem eventu.
- Reguły sprawdzane przez agregat przy przyjęciu komendy to nie polityki. Polityka zawsze reaguje na event.

## Hotspoty

| Hotspot | Wymagania | Kiedy rozstrzygnąć |
|---------|-----------|--------------------|
| Skąd Order bierze ceny: pyta Inventory czy dostaje je w komendzie? | DOM-2 | etap 1 |
| Cena w koszyku inna niż w chwili złożenia zamówienia | DOM-2 | etap 1 (API), etap 3 (UI) |
| Dostępność z katalogu jest nieaktualna w chwili rezerwacji | MAG-2 | etap 3 |
| Rezerwować już przy złożeniu? Wtedy nie ma REJECTED, ale Order i Inventory muszą być spójne naraz | MAG-1 | etap 2 |
| Agregat Inventory: produkt czy rezerwacja zamówienia? | MAG-1, MAG-5 | etap 2 |
| Brak towaru kończy zamówienie w REJECTED (ścieżka nieszczęśliwa) | MAG-1 | etap 2 |
| Polityka synchroniczna w etapach 1–5, asynchroniczna od etapu 6? | – | etap 2, etap 6 |
| Przy asynchronicznej rezerwacji klient widzi PLACED i czeka | UC-7 | etap 6 |
| Choreografia (polityka u odbiorcy) czy orkiestracja sagą w Order? | – | etap 6 |
| Katalog i magazyn w jednym kontekście? | DOM-1 | etap 10 |

Hotspoty z ramki UC-3, do sesji o płatności w etapie 5:

- Komendę Pay przyjmuje Payment, a nie Order. Prób płatności może być wiele, a klucz trzyma Payment (ZAM-3, PAY-5).
- Przekierowanie do bramki z callbackiem zamiast wywołania bramki. To zmieniłoby PAY-3 i PAY-4.

## Wpływ na wymagania

Sesja nie zmienia `wymagania.md`. Wszystkie hotspoty są otwarte i trafią do doprecyzowania wymagań w etapach z tabeli powyżej. Nazwy statusów w cyklu życia zostają, a eventy dostały nazwy domenowe.
