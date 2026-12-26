# EatIT

Android aplikace, která hlídá potraviny doma a jejich data spotřeby.

Semestrální projekt do předmětu AP7MT Mobilní technologie (UTB ve Zlíně).

| Zásoby | Přidání | Nákupní seznam | Statistiky |
|---|---|---|---|
| ![Seznam zásob seřazený podle data spotřeby](screenshots/zasoby.png) | ![Formulář s produktem nalezeným podle čárového kódu](screenshots/pridani.png) | ![Nákupní seznam s koupenými položkami](screenshots/nakupni-seznam.png) | ![Statistika snědeno a vyhozeno](screenshots/statistiky.png) |

## Co aplikace dělá

EatIT pomáhá nevyhazovat jídlo. Produkt přidáš naskenováním čárového kódu, datum spotřeby přečte kamera z obalu a ráno přijde upozornění, co brzy projde.

- **Přidání produktu:** čárový kód kamerou nebo z klávesnice, název, značka a fotka z Open Food Facts; produkty bez kódu ručně s našeptáváním.
- **Datum spotřeby z obalu:** aplikace rozpozná datum v obrazu kamery, uživatel ho jen potvrdí.
- **Zásoby:** lednice, mrazák a spíž, seřazené podle data; prošlé a brzy končící jsou barevně označené.
- **Snědeno / vyhozeno:** odepsání po kusech a statistika za 30 dní nebo celkem včetně nejčastěji vyhazovaných potravin.
- **Nákupní seznam:** došlou potravinu nabídne k nákupu a po doplnění zásob ji sám odškrtne.
- **Denní upozornění** kolem 8:00; kolik dní předem, se volí v nastavení.
- **Bez internetu** funguje všechno kromě vyhledání nového kódu; jednou nalezený produkt i jeho fotka zůstávají v telefonu.
- Čeština a angličtina, světlý a tmavý režim, velké písmo, TalkBack a displej na šířku.

## Technologie

| Oblast | Použito |
|---|---|
| UI | Kotlin, Jetpack Compose, Material 3, Navigation Compose, Coil |
| Architektura | ViewModel, StateFlow, coroutines, Hilt |
| Data | Room, DataStore |
| Síť | Retrofit, OkHttp, kotlinx.serialization |
| Kamera | CameraX, ML Kit (čárové kódy a text, modely jsou v aplikaci) |
| Na pozadí | WorkManager |
| Sestavení | Gradle Version Catalog, R8 |

Verze knihoven jsou v [`gradle/libs.versions.toml`](gradle/libs.versions.toml).

## Architektura

```
ui       obrazovky v Compose a jejich ViewModely
 │
domain   modely, rozhraní repozitářů a pravidla: stav expirace, čtení data z textu, denní přehled
 ▲
data     repozitáře nad Room, DataStore a Open Food Facts API
```

- `ui` zná jen `domain`. Odpovědi API (DTO) nepouštím z `data` ven, mapují se na modely.
- Zdrojem pravdy je databáze v telefonu: obrazovky sledují `Flow` z Room a změna se projeví sama.
- `work` a `notification` obsluhují denní upozornění, `di` spojuje části dohromady přes Hilt.

Zdrojový kód je v [`app/src/main/java/cz/ap7mt/eatit`](app/src/main/java/cz/ap7mt/eatit).

## Sestavení a spuštění

Potřeba je Android Studio s podporou AGP 9.5 a zařízení nebo emulátor s Androidem 8.0 (API 26) a novějším. **API klíč není potřeba.**

1. `git clone https://github.com/SoftGene/EatIT.git`
2. Otevřít složku v Android Studiu a počkat na synchronizaci Gradlu.
3. Spustit konfiguraci `app`.

Z příkazové řádky (na Windows `gradlew.bat`, `JAVA_HOME` musí ukazovat na JDK 17 nebo novější, `ANDROID_HOME` na Android SDK):

```
./gradlew installDebug
```

### Release a podpis

```
./gradlew assembleRelease
```

Z čistého klonu vznikne nepodepsané `app-release-unsigned.apk`. Podepsané `app-release.apk` se sestaví, když jsou v `~/.gradle/gradle.properties` (mimo repozitář) tyto řádky:

```
EATIT_KEYSTORE_FILE=C:/cesta/k/eatit-release.jks
EATIT_KEYSTORE_PASSWORD=heslo
EATIT_KEY_ALIAS=eatit
```

Úložiště klíčů musí být PKCS12, tedy se stejným heslem pro klíč i celý soubor; takové vytváří `keytool`.

## Testy

```
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest
```

- **Unit testy** ověřují pravidla v `domain`, ViewModely, čtení odpovědí Open Food Facts (na uložených skutečných odpovědích a místním serveru) a kontrast barev.
- **Testy na zařízení** ověřují databázi, obrazovky, navigaci, přístupnost a denní upozornění. Potřebují spuštěný emulátor nebo telefon a internet nepoužívají.

## Bezpečnost

Aplikace prošla auditem podle třinácti bodů kurzu; nálezy, důkazy a opravy jsou v [AUDIT.md](AUDIT.md).

Zásoby, nákupní seznam ani statistika neopouštějí telefon, kromě zálohy Androidu, do které jdou jen databáze a nastavení. Do Open Food Facts se posílá jen čárový kód. Obraz z kamery se zpracovává v telefonu a neukládá se; knihovna ML Kit posílá Googlu technické údaje o svém běhu.

## Data a licence

- Údaje o produktech: [Open Food Facts](https://world.openfoodfacts.org), licence [ODbL](https://opendatacommons.org/licenses/odbl/1-0/).
- Fotky produktů, i ty na snímcích obrazovky výše: přispěvatelé Open Food Facts, licence [CC BY-SA](https://creativecommons.org/licenses/by-sa/3.0/).
- API: [REST přes HTTPS, bez klíče](https://openfoodfacts.github.io/openfoodfacts-server/api/).

## Autor

Pavel Sakalou
