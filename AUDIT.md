# Bezpečnostní audit

Audit release varianty aplikace EatIT podle třinácti bodů z lekce [Bezpečnost](https://www.michalmiklas.cz/vyuka/mobilni-technologie/lekce-13-bezpecnost.html) a dvou řádků navíc (zálohy, sdílené soubory).

- **Datum:** 26. 12. 2026
- **Auditovaný stav:** commit `c5c1a4b`, `./gradlew assembleRelease` (R8 zapnuté)
- **Prostředí:** emulátor Pixel 8; release APK podepsané ladicím klíčem, aby šlo nainstalovat
- **Co aplikace chrání:** seznam potravin v domácnosti, nákupní seznam a statistiku. Nemá účty, hesla, platby ani vlastní server.

Závažnost = co útočník získá × jak snadno.

## Přehled

| # | Bod | Nález | Závažnost | Oprava | Stav |
|---|---|---|---|---|---|
| 1 | Tajemství v kódu | Žádné. Open Food Facts nevyžaduje API klíč. | N/A | – | ok |
| 2 | Tajemství v historii Gitu | Žádné ve 47 commitech; žádný `.jks`, `.keystore` ani `local.properties`. | N/A | – | ok |
| 3 | Exportovaná komponenta bez ochrany | Exportované jsou čtyři komponenty: `MainActivity` (spouštěč) a tři z knihoven, všechny tři chráněné systémovým oprávněním. | N/A | – | ok |
| 4 | Intent redirection | Netýká se: aplikace nečte žádný `Intent` z příchozích dat a žádný takový nespouští. | N/A | – | ok |
| 5 | WebView s JavaScriptem | Netýká se: aplikace nemá WebView. | N/A | – | ok |
| 6 | `addJavascriptInterface` | Netýká se: aplikace nemá WebView. | N/A | – | ok |
| 7 | SQL injekce | Žádná. Všech 19 dotazů je v `@Query` s parametry. | N/A | – | ok |
| 8 | Logování osobních údajů | Vlastní kód v release neloguje produkty ani kódy. ML Kit posílá Googlu vlastní telemetrii. | nízká | viz [bod 8](#8-logování-osobních-údajů) | přijaté riziko |
| 9 | `debuggable` v release | Atribut v manifestu release není. | N/A | – | ok |
| 10 | Nevalidovaný vstup | Název a značka z Open Food Facts se ukládají bez omezení délky a znaků (`OpenFoodFactsMapper.kt:15–21`). Příliš dlouhý název natrvalo znemožní spuštění aplikace. | **střední** | text na vstupu očistit a zkrátit na 150 znaků, commit „Limit product texts from outside“ | **opraveno** |
| 11 | Task hijacking | `minSdk` 26 zahrnuje Android 8–10, kde útok existuje. `launchMode`, `taskAffinity` ani `allowTaskReparenting` nejsou nastavené. | nízká | viz [bod 11](#11-task-hijacking) | přijaté riziko |
| 12 | Nezabezpečený deep link | Netýká se: žádný intent filter s `VIEW`. Navigation cizí odkaz nepřijme (vyzkoušeno). | N/A | – | ok |
| 13 | Zastaralé závislosti | CameraX přináší `guava` 33.2.1-jre se známou zranitelností CVE-2026-102554. | nízká | vynucená verze 33.8.0-android, commit „Force guava without CVE-2026-102554“ | **opraveno** |
| Z1 | Zálohy | `allowBackup="true"` a oba soubory pravidel jsou nevyplněné šablony: zálohuje se všechno, i do nešifrovaného cloudu. | nízká | vyjmenované soubory a jen šifrovaný cloud, commit „Back up only the pantry and settings, encrypted“ | **opraveno** |
| Z2 | Sdílené soubory | Netýká se: aplikace nemá `FileProvider` a žádné soubory nesdílí. | N/A | – | ok |
| – | Velikost aplikace | 67,3 MB, z toho 61,5 MB nativní knihovny ML Kitu pro čtyři architektury. | N/A | viz [velikost](#velikost-aplikace) | odloženo |

## Důkazy

### 1 Tajemství v kódu

`grep -rniIE "api_?key|token|secret|password|bearer"` přes `app/src/main`, skripty Gradle a README: bez výsledku. V `classes.dex` z release APK hledání vzorů klíčů (`AIza…`, `BEGIN PRIVATE`, `api_key`) našlo jen názvy hlaviček v telemetrické knihovně Googlu, žádnou hodnotu.

### 2 Tajemství v historii Gitu

- `git log -p --all | grep -aniE "api_?key|token|secret|password|bearer"`: bez výsledku (22 088 řádků historie).
- `git log --all --name-only` s filtrem na `jks`, `keystore`, `p12`, `local.properties`, `.env`, `apk`: bez výsledku.
- `.gitignore` obsahuje `*.jks`, `*.keystore`, `keystore.properties` a `local.properties`.

### 3 Exportované komponenty

Sloučený manifest release varianty: `app/build/intermediates/merged_manifests/release/processReleaseManifest/AndroidManifest.xml`.

| Komponenta | Odkud | Proč je exportovaná | Ochrana |
|---|---|---|---|
| `MainActivity` | aplikace | ikona v launcheru | z příchozího intentu se nic nečte |
| `SystemJobService` | WorkManager | spouští ji systém | `BIND_JOB_SERVICE` (jen systém) |
| `DiagnosticsReceiver` | WorkManager | diagnostika přes `adb` | `DUMP` (jen systém a adb) |
| `ProfileInstallReceiver` | ProfileInstaller | instalace profilu přes `adb` | `DUMP` (jen systém a adb) |

Oprávnění: aplikace sama žádá `INTERNET`, `CAMERA` a `POST_NOTIFICATIONS`. Z knihoven přibyla `ACCESS_NETWORK_STATE` (WorkManager a telemetrie ML Kitu), `WAKE_LOCK`, `RECEIVE_BOOT_COMPLETED` a `FOREGROUND_SERVICE` (WorkManager). Všechna čtyři jsou běžná oprávnění, na která se systém neptá. WorkManager je potřebuje, aby ranní upozornění přežilo restart telefonu.

### 4 Intent redirection

`getParcelableExtra`, `getStringExtra` ani čtení `activity.intent` v kódu nejsou. Aplikace vytváří tři intenty a všechny mají pevný cíl: vlastní `MainActivity` z oznámení (`FLAG_IMMUTABLE`) a dvě obrazovky systémového nastavení (`CameraPermission.kt`, `SettingsScreen.kt`).

### 5 a 6 WebView

`WebView`, `setJavaScriptEnabled` ani `addJavascriptInterface` se nevyskytují ve zdrojovém kódu ani v `classes.dex` z release APK.

### 7 SQL injekce

`rawQuery`, `execSQL`, `@RawQuery` a `SimpleSQLiteQuery` v kódu nejsou. Hledání v názvech (`ProductDao.search`) spojuje `'%' || :query || '%'` až v SQL, hodnota jde jako parametr.

### 8 Logování osobních údajů

Vyzkoušeno na emulátoru s filtrem na proces aplikace: vyhledat kód 3017620422003, uložit produkt, otevřít skener.

- **Debug:** v logu jsou adresy požadavků včetně čárového kódu (`HttpLoggingInterceptor`, úroveň `BASIC`).
- **Release:** kód, název ani adresa v logu nejsou. Interceptor se přidává jen při `BuildConfig.DEBUG` (`NetworkModule.kt`).
- Tři volání `Log.w` ve skeneru zapisují jen chybu kamery nebo ML Kitu, ne přečtený text.
- `ExpiryDigestWorker` nedostává žádné `inputData`.

**Přijaté riziko:** ML Kit si v release variantě ukládá a odesílá vlastní události (`TransportRuntime`, `FIREBASE_ML_SDK`, cíl `firebaselogging.googleapis.com`). Podle [dokumentace](https://developers.google.com/ml-kit/android-data-disclosure) jde o údaje o zařízení, aplikaci a výkonu; obrázky se zpracovávají v telefonu. SDK nemá oficiální vypínač. V Google Play by se to muselo uvést ve formuláři Data safety.

### 9 Debuggable

`aapt2 dump xmltree --file AndroidManifest.xml` na release APK: atribut `debuggable` chybí. Kontrola na debug APK ho najde s hodnotou `true`, příkaz tedy funguje.

### 10 Nevalidovaný vstup

| Vstup | Kontrola |
|---|---|
| Čárový kód ze skeneru i z klávesnice | `BarcodeInput.isValid`: jen číslice, délka 8, 12 nebo 13 |
| Datum z obalu | `ExpiryDateParser`: jen existující datum, uživatel ho potvrzuje |
| Počet kusů | rozsah 1–99 |
| Adresa fotky z Open Food Facts | jen `https://` |
| **Název a značka z Open Food Facts** | **jen neprázdný text, bez omezení délky a znaků** |
| Název psaný rukou, položka nákupního seznamu | jen neprázdný text |

Databázi Open Food Facts může upravit kdokoli. **Vyzkoušeno:** po uložení produktu s názvem o 3 000 000 znacích aplikace spadne s `SQLiteBlobTooBigException: Row too big to fit into CursorWindow` a stejně spadne při každém dalším spuštění. Pomůže jen vymazání dat, tedy ztráta všech zásob. Útočník nic nepřečte a oběť musí naskenovat právě upravený produkt, proto střední závažnost.

**Oprava:** `ProductText.clean` odstraní neviditelné a řídicí znaky (i ty, které obracejí směr textu), spojí řádky a zkrátí název a značku na 150 znaků. Adresa fotky delší než 500 znaků se zahodí. Stejný limit platí pro text psaný nebo vložený do formuláře a nákupního seznamu. Hlídá to pět testů v `OpenFoodFactsMapperTest` a po jednom v `BatchFormViewModelTest` a `ShoppingViewModelTest`; před opravou všech sedm selhalo.

### 11 Task hijacking

Aplikace nemá přihlášení ani jiná citlivá pole, takže podvržená obrazovka nemá co vylákat. `taskAffinity=""` brání jen první verzi útoku a zvýšení `minSdk` na 30 by vyřadilo starší telefony. Na Androidu 11 a novějším chrání systém.

### 12 Deep linky

Ve sloučeném manifestu není žádný filtr s `VIEW`. `MainActivity` je ale exportovaná a Navigation Compose příchozí intent sama prohlíží, proto jsem zkusil otevřít vnitřní obrazovky zvenku na release sestavení:

```
adb shell am start -n cz.ap7mt.eatit/.MainActivity -a android.intent.action.VIEW -d "android-app://androidx.navigation/cz.ap7mt.eatit.ui.navigation.SettingsRoute"
```

Stejně pro `AddBatchRoute`, `EditBatchRoute` a `BatchDetailRoute` a pro `SettingsRoute` přes `android-support-nav:controller:deepLinkIds`. Vždy se otevřela jen úvodní obrazovka. Odpovídá to zdrojovému kódu Navigation 2.10.2: `shouldTrustIntent` přijme tyto extras jen od vlastní aplikace.

### 13 Závislosti

Všech 254 knihoven z `./gradlew :app:dependencies --configuration releaseRuntimeClasspath` jsem porovnal s databází zranitelností [OSV](https://osv.dev). Jako kontrola posloužil `okhttp` 4.9.0, u kterého databáze zranitelnost správně hlásí.

- **Nález:** `com.google.guava:guava:33.2.1-jre`, [CVE-2026-102554](https://osv.dev/vulnerability/GHSA-xxph-c9ww-hj94) (vyčerpání paměti při deserializaci), opraveno ve verzi 33.7.2. Přináší ji `camera-compose` 1.7.0.
- **Dopad v EatIT:** databáze ji hodnotí jako vysokou, tady je nízká. Vlastní kód nic nedeserializuje přes `ObjectInputStream` a zranitelné třídy (`CompactHashMap`, `CompactHashSet`, `MapMakerInternalMap`) R8 z release APK odstranil (`mapping/release/usage.txt`).
- **Oprava:** `constraints` v `app/build.gradle.kts` vynucují verzi 33.8.0-android, dokud ji nepřinese sama CameraX. Po opravě hledání v OSV nenašlo žádnou zranitelnost (254 knihoven) a skener v release sestavení funguje.
- **Novější verze bez známé zranitelnosti těch současných:** Compose BOM 2026.12.00, `core-ktx` 1.20.0, `activity-compose` 1.13.1, Hilt 2.61, Coil 3.7.0. Aktualizace je odložená na dobu po odevzdání. Coil 3.7.0 navíc nejde sestavit s Hiltem 2.60.1, protože používá metadata Kotlinu 2.5.
- Gradle Wrapper má `distributionSha256Sum`.

### Z1 Zálohy

Vyzkoušeno přes testovací `LocalTransport`: záloha, odinstalace, instalace, obnova. S šifrováním i bez něj se vrátilo všechno: databáze, nastavení, `profileInstalled` i cizí zkušební soubor `databases/other.db`. Do zálohy by se tak dostala i telemetrická databáze ML Kitu. Heslo ani klíč v datech není, proto nízká závažnost.

**Oprava:** `allowBackup` zůstává zapnuté, protože přijít při výměně telefonu o seznam zásob by byla škoda. Oba soubory pravidel teď vyjmenovávají jen databázi `eatit.db` (s `-wal` a `-shm`) a nastavení. Stejná zkouška po opravě na Androidu 17:

| Záloha | Výsledek |
|---|---|
| cloud bez šifrování | nevytvoří se |
| cloud se šifrováním | obnoví se jen databáze a nastavení |
| přenos přímo do nového telefonu | obnoví se jen databáze a nastavení |

Pravidla pro Android 8–11 (`backup_rules.xml`) mají stejný obsah, ale na zařízení s touto verzí vyzkoušená nejsou. Android 8 navíc podmínku šifrování nezná.

### Z2 Sdílené soubory

Ve sloučeném manifestu jsou dva providery, `InitializationProvider` a `MlKitInitProvider`, oba `exported="false"`. Snímky z kamery se zpracovávají v paměti a neukládají se.

### Velikost aplikace

Release APK má 67 305 181 bajtů. Nativní knihovny: x86 17,8 MB, x86_64 17,6 MB, arm64-v8a 16,1 MB, armeabi-v7a 10,1 MB. Kód má po R8 2,8 MB. Čtyři architektury jsou v jednom APK proto, aby šlo nainstalovat na každé zařízení i emulátor. Při vydání přes App Bundle by telefon stáhl jen jednu.

## Další kontroly

- **Síť:** `network_security_config.xml` zakazuje nešifrované HTTP pro všechny adresy a důvěřuje jen systémovým certifikátům.
- **Data v telefonu:** databáze není šifrovaná. Leží v soukromém úložišti aplikace a neobsahuje citlivé údaje; přijaté riziko.

## Co bych doplnil v produkci

1. **Ověřování závislostí** (`gradle/verification-metadata.xml`) a automatickou kontrolu zranitelností v CI, aby nález jako u `guava` přišel sám.
2. **Vydávání přes App Bundle a Play App Signing**: menší stažení a podpisový klíč uložený mimo počítač vývojáře.
3. **Hlášení pádů se souhlasem uživatele**, protože pád způsobený daty z cizí databáze by se jinak vývojář nedozvěděl.
