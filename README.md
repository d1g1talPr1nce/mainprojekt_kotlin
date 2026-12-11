# QRGuard

### Hlavní projekt v předmětu Mobilní technologie

**Tým:** Jaroslav Zvoníček, Michal Chvosta, Karel Typovský

Android aplikace v Kotlinu, která načte QR kód kamerou, zobrazí odkaz a upozorní na možné
rizikové znaky. Uživatel si odkaz prohlédne dřív, než ho otevře, a může si kontrolu uložit
do historie.

---

## Co aplikace umí dnes

- Naskenovat QR kód kamerou (CameraX + ML Kit).
- Zobrazit celý odkaz a zvýraznit doménu, na kterou skutečně vede.
- Upozornit na nezabezpečené `http://`, IP adresu místo domény a známý zkracovač odkazů.
- Rozpoznat IP adresu i v číselném, šestnáctkovém a zkráceném zápisu (`0xC0A80001`, `192.168.1`).
- Odhalit trik se zavináčem a zpětným lomítkem (`http://banka.cz@podvod.cz`).
- Otevřít odkaz v Chrome Custom Tabs až po stisknutí tlačítka, u upozornění nejdřív
  přes potvrzovací dialog.
- Zkopírovat odkaz do schránky a sdílet ho.
- Zobrazit srozumitelnou zprávu, když QR kód webový odkaz neobsahuje.
- Uložit kontrolu do historie tlačítkem na obrazovce Výsledek (každou jen jednou).
- Zobrazit historii kontrol od nejnovější, otevřít z ní uloženou kontrolu
  a smazat jednu kontrolu (s možností „Zpět“). Celou historii smaže obrazovka Nastavení.

## Rozšíření zadání

Na doporučení vyučujícího aplikaci rozšiřujeme o práci se sítí a externím bezpečnostním API:

1. **Rozbalení zkráceného odkazu** – u `bit.ly` a podobných aplikace na tlačítko zjistí,
   kam odkaz doopravdy vede, a cílovou adresu znovu zkontroluje pravidly.
2. **Ověření přes Google Safe Browsing** – na tlačítko ověří, zda adresa není na seznamu
   phishingu nebo malwaru.
3. **Skenování z obrázku v galerii** – QR kód z fotky nebo screenshotu.
4. **Nastavení** – vypnutí online kontrol, souhlas s odesíláním adres, smazání celé historie.
5. **Bezpečnější otevření odkazu** – potvrzovací dialog při upozorněních.

### Pravidla platná pro celé rozšíření

- **Nic se neděje automaticky.** Síťový požadavek proběhne jen po stisku tlačítka.
  Naskenovanou stránku aplikace sama nikdy nenavštíví.
- **Rozbalování se ptá jen zkracovače.** Požadavek jde pouze na hostitele ze seznamu
  zkracovačů. Vede-li přesměrování jinam, aplikace se zastaví a cílovou adresu jen zobrazí.
- **Aplikace nikdy netvrdí, že je odkaz bezpečný.** Výsledek Safe Browsing „adresa není
  na seznamu hrozeb“ neznamená „bezpečné“.
- **Před prvním online ověřením uživatel souhlasí** s odesláním adresy Googlu.
- **API klíč nepatří do Gitu** – je v `local.properties` a do kódu se dostane přes `BuildConfig`.

## Spuštění

Potřebuješ Android Studio, JDK 17 nebo novější a Android SDK. Zařízení nebo emulátor
musí mít Android 8.0 (API 26) a vyšší.

```bash
git clone git@github.com:d1g1talPr1nce/mainprojekt_kotlin.git
cd mainprojekt_kotlin
./gradlew assembleDebug      # sestavení
./gradlew test               # jednotkové testy
```

V Android Studiu stačí projekt otevřít a spustit konfiguraci `app`.

### Nastavení API klíče

Klíč k Safe Browsing se do Gitu nedává. Zapiš ho do `local.properties`, který je
v `.gitignore`:

```properties
SAFE_BROWSING_API_KEY=tvuj_klic
```

Build ho předá do `BuildConfig.SAFE_BROWSING_API_KEY`. Bez klíče aplikace funguje dál,
jen online ověření ohlásí, že není nastavené. Po změně klíče je potřeba projekt znovu
sestavit (Build → Rebuild Project).

Klíč se posílá v hlavičce `X-Goog-Api-Key`, ne v adrese požadavku.

#### Klíč v aplikaci není tajný

Hodnota z `BuildConfig` je v APK jako čitelný text, takže kdo má APK, klíč z něj vytáhne.
`local.properties` chrání jen před tím, aby se klíč dostal do Gitu. Škodu z ukradeného klíče
proto omezujeme v Google Cloud Console (APIs & Services → Credentials → náš klíč):

1. **API restrictions → Restrict key → jen Safe Browsing API.** Klíč pak nejde použít
   na jiné (placené) Google služby.
2. **Kvóta** (APIs & Services → Safe Browsing API → Quotas): snížit denní limit dotazů na
   hodnotu, která stačí pro testování. Zneužitý klíč pak nevyčerpá víc.

*Application restrictions → Android apps* (balíček `cz.utb.qrguard` + SHA-1 certifikátu)
záměrně nepoužíváme. Google ho ověřuje podle hlaviček `X-Android-Package` a `X-Android-Cert`,
které posílají jeho knihovny; naše přímé HTTP volání je neposílá, takže by Google
požadavky odmítl. Kdybychom je posílali ručně, nic by to nechránilo – název balíčku i otisk
certifikátu jsou veřejně čitelné z APK a útočník je pošle taky.

Skutečně tajný klíč by vyžadoval vlastní server, který dotaz na Google provede za aplikaci.
To je mimo rozsah projektu (bez serveru a účtů).

## Architektura

```
cz.utb.qrguard
├── model/          UrlAnalyzer – pravidla kontroly odkazu, ScanResult
├── data/           Room: entita, DAO, HistoryRepository
├── ui/screens/     Skener, Výsledek, Historie
├── ui/navigation/  NavHost a dolní lišta
├── ui/viewmodel/   ScanViewModel a jeho stavy
├── ui/util/        otevření odkazu, kopírování, sdílení
└── ui/theme/       barvy a typografie
```

Obrazovky jsou v Compose a samy nic nevyhodnocují – čtou stav z `ScanViewModel`
a hlásí mu události. Pravidla kontroly odkazu jsou v `UrlAnalyzer`, který nezávisí
na Androidu, takže je pokrytý běžnými jednotkovými testy.

Historie se ukládá přes `HistoryRepository`. ViewModel zná jen toto rozhraní, o Room
nic neví a dá se v testech nahradit.

### Společná rozhraní

Aby mohl každý pracovat zvlášť, domluvili jsme si rozhraní dřív než implementace:

```kotlin
interface ShortLinkExpander {
    suspend fun expand(url: String): ExpansionResult
}

interface SafeBrowsingChecker {
    suspend fun check(url: String): SafetyVerdict
}

interface HistoryRepository {
    fun observeAll(): Flow<List<ScanResult>>
    suspend fun save(result: ScanResult)
    suspend fun delete(id: Long)
    suspend fun deleteAll()
}
```

`ExpansionResult` a `SafetyVerdict` budou sealed třídy (úspěch, chyba, bez internetu),
podobně jako `ScanUiState`.

## Rozdělení práce

| Člen | Oblast | Úkoly |
|------|--------|-------|
| Karel Typovský | rozhraní a navigace | Otevření v prohlížeči a potvrzovací dialog, online kontroly ve Výsledku, obrazovka Nastavení, detail z historie, kopírování a sdílení |
| Jaroslav Zvoníček | skenování a ověření odkazu | `ShortLinkExpander`, `SafeBrowsingChecker`, skenování z galerie, svítilna, punycode a přihlašovací údaje v URL |
| Michal Chvosta | data, historie a kvalita | Room a `HistoryRepository`, obrazovka Historie, mezipaměť online výsledků, testy, README |

Každý úkol má vlastní větev a pull request. Před sloučením do `main` ho schválí jiný
člen týmu.

## Použité knihovny

CameraX, ML Kit Barcode Scanning, Jetpack Compose s Material 3, Navigation Compose,
Room (+ KSP), Chrome Custom Tabs. Online kontroly používají `HttpURLConnection`
a `org.json` ze standardní knihovny Androidu – bez dalších závislostí.
Testy: JUnit 4 a kotlinx-coroutines-test (ViewModely), síť v testech nahrazují falešné
implementace rozhraní `JsonPoster` a `RedirectFetcher`.

## Snímky obrazovky

> Doplníme, až budou hotové obrazovky Historie a Nastavení.
