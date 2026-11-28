# EatIT

Android aplikace pro hlídání potravin doma a jejich dat spotřeby.

## Zadání

Semestrální projekt do předmětu AP7MT Mobilní technologie (UTB ve Zlíně).

EatIT pomáhá nevyhazovat jídlo. Produkt se přidá naskenováním čárového kódu, údaje se načtou z Open Food Facts a datum spotřeby aplikace přečte kamerou přímo z obalu. Zásoby jsou rozdělené na lednici, mrazák a spíž, seřazené podle data spotřeby, a každé ráno přijde upozornění, co brzy projde.

### Plánované funkce

- skenování čárových kódů (CameraX + ML Kit) a načtení produktu z Open Food Facts
- rozpoznání data spotřeby z obalu kamerou
- zásoby podle místa (lednice, mrazák, spíž) seřazené podle data spotřeby
- ruční přidání produktů bez čárového kódu
- denní upozornění na potraviny, kterým končí datum (WorkManager)
- statistika snědeno / vyhozeno
- nákupní seznam
- offline režim (Room, DataStore)
- čeština a angličtina

## Zdroj dat

[Open Food Facts API](https://openfoodfacts.github.io/openfoodfacts-server/api/) — REST, HTTPS, bez API klíče. Data: Open Food Facts (licence ODbL), obrázky CC BY-SA.

## Technologie

Kotlin, Jetpack Compose, Material 3, Navigation Compose, ViewModel + StateFlow, Hilt, Retrofit + kotlinx.serialization, Room, DataStore, CameraX, ML Kit, WorkManager.

## Sestavení

1. Otevřít projekt v Android Studiu.
2. Spustit konfiguraci `app` na emulátoru nebo zařízení s Androidem 8.0 (API 26) a novějším.

Žádný API klíč není potřeba.

## Autor

Pavel Sakalou