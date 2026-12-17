# Mockupy UI

Źródło: `order-system-playground.sketch` (Sketch). Każdy UC ma w nim własną stronę, a symbole są wspólne na stronie „Symbols”. Obok pliku leży eksport ekranów każdego UC (PNG 2x) z indeksem.

- [UC-2: klient składa zamówienie](uc-2-skladanie-zamowienia.md)

## Symbole a komponenty MUI

| Symbol | Komponent MUI |
|---|---|
| `AppBar` | `<AppBar position="static">` z `<Toolbar>` |
| `Button/Contained` | `<Button variant="contained">` |
| `TextField/Outlined` | `<TextField variant="outlined" required>` |
| `TextField/Outlined error` | `<TextField error helperText="…">` |
| `Alert/Success`, `Alert/Warning`, `Alert/Error` | `<Alert severity="success \| warning \| error">` |
| `Chip/Warning`, `Chip/Error` | `<Chip color="warning \| error" variant="outlined">` |
| `Summary/Row`, `Summary/Total` | `<Stack direction="row" justifyContent="space-between">` z `<Typography>` |
| `Cart/Item row` | `<ListItem>` z `<Typography>`, stepperem ilości (własny komponent) i `<IconButton>` do usuwania |
| styl warstwy `Paper` | `<Paper>` (karty) |

Odstępstwa od MUI w mockupach: czcionka Helvetica Neue zamiast Roboto, znaki Unicode zamiast ikon Material.
