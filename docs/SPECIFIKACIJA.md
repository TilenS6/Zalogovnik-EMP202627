# Zalogovnik: funkcionalna specifikacija

|                         |                                                                                                                                                                                              |
| ----------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **Člani**               | Tilen Stemecki (vpisna številka 63240299)                                                                                                                                                    |
| **Repozitorij**         | https://github.com/TilenS6/Zalogovnik-EMP202627                                                                                                                                              |
| **Platforma in orodja** | Android, Kotlin + Jetpack Compose (Material 3), CameraX, ML Kit Barcode Scanning, Google Maps SDK (Maps Compose), Google Play Services Location, Retrofit + OkHttp, zaledni REST API (HTTPS) |
| **Različica dokumenta** | 1.0, 2026-12-08                                                                                                                                                                              |

---

## 1. Uvod

### 1.1 Namen

Zalogovnik je Android aplikacija za popisovanje zaloge in lastnine podjetja. Popisovalec se prijavi, s kamero prebere črtno ali QR kodo predmeta (ali ID vnese ročno), predmet pa označi z imenom, ID-jem, lokacijo, nadmorsko višino in komentarjem. Oznake se shranijo na zavarovan strežnik, kjer jih je mogoče iskati in brisati. Aplikacija pomaga pri popisu in pri iskanju izgubljenih predmetov.

### 1.2 Uporabniki

| Vloga       | Opis                                                                                                           |
| ----------- | -------------------------------------------------------------------------------------------------------------- |
| Popisovalec | Prijavljen uporabnik, ki na lokaciji popisuje zalogo ali lastnino in vsak predmet označi z ID-jem in lokacijo. |

### 1.3 Obseg

**Aplikacija omogoča:**

- prijavo z uporabniškim imenom in geslom ter zavarovan dostop do strežnika s žetonom (JWT),
- skeniranje črtne ali QR kode predmeta s kamero zadnjega objektiva (ML Kit),
- ročni vnos ID-ja predmeta,
- samodejno izpolnitev zemljepisne širine, dolžine in nadmorske višine z GNSS lokacijo naprave,
- izbiro lokacije na Google zemljevidu ter ročni vnos ali spremembo koordinat,
- shranjevanje oznak predmetov (ime, ID, lokacija, komentar) na zavarovan strežnik,
- hitro posodabljanje lokacije že popisanega predmeta s ponovnim skeniranjem (čas zadnjega vnosa se osveži),
- iskanje predmetov po imenu s seznamom rezultatov in podrobnostmi ob izboru,
- brisanje predmeta po skeniranju; predmet in vsi njegovi vnosi se trajno izbrišejo iz baze,
- hramba vnosov (zgodovine) predmetov v bazi; ob izbrisu predmeta se njegovi vnosi pobrišejo,
- preverjanje obveznih polj (ime, ID) pred shranjevanjem.

**Izven obsega** (v tej različici aplikacija tega ne dela):

- delo brez povezave: oznak ni mogoče shraniti, iskati ali brisati brez omrežja,
- registracija novih uporabnikov in upravljanje vlog (uporabniki se ustvarijo na strežniku),
- uvoz in izvoz podatkov (CSV, Excel),
- predpomnjenje (cache) zemljevida za uporabo brez povezave.

### 1.4 Slovar pojmov

| Pojem                           | Pomen v tej aplikaciji                                                                                                                         |
| ------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------- |
| Oznaka predmeta                 | Zapis z ID-jem, imenom, koordinatami, nadmorsko višino, komentarjem in uporabnikom, ki ga je ustvaril (`MarkItemData`). Shranjen na strežniku. |
| ID                              | Niz, ki enolično določa predmet. Pride iz skenirane kode ali ročnega vnosa. Obvezen.                                                           |
| Žeton (JWT)                     | Podpisan niz, ki ga strežnik izda ob uspešni prijavi in ga aplikacija pošlje v glavi vsake zahteve. Veljavnost 12 ur.                          |
| Zemljepisna širina (latitude)   | Vrednost v stopinjah med -90 in 90, prikazana na 5 decimalk. Privzeto 0.0.                                                                     |
| Zemljepisna dolžina (longitude) | Vrednost v stopinjah med -180 in 180, prikazana na 5 decimalk. Privzeto 0.0.                                                                   |
| Nadmorska višina                | Vrednost v metrih, prikazana na 2 decimalki. Privzeto 0.0.                                                                                     |
| Zadnja znana lokacija           | Lokacija, ki jo vrne Google Play Services (`lastLocation`); če ni na voljo, se zahteva trenutna lokacija (GNSS).                               |
| Google zemljevid                | Interaktivni zemljevid iz Google Maps SDK, na katerem uporabnik s klikom izbere točko.                                                         |

---

## 2. Funkcionalne zahteve

**Prioriteti (MoSCoW):** **Must**: brez tega aplikacija nima smisla, mora delovati na zagovoru. **Should**: pomembno, naredite, če je le mogoče. **Could**: dobrodošlo, če ostane čas. **Won't**: zavestno izpuščeno.

### US-01: Prijava v aplikacijo

**Kot** popisovalec **želim** da se prijavim z uporabniškim imenom in geslom, **da** dostopam do podatkov na strežniku.

**Prioriteta:** Must

```gherkin
Scenario: uspešna prijava
  Given je odprt zaslon "Login" in uporabnik ima veljavne podatke
  When vnese uporabniško ime in geslo ter pritisne "Sign in"
  Then strežnik vrne žeton (JWT), aplikacija odpre zaslon "Scan" in žeton shrani varno (EncryptedSharedPreferences)

Scenario: napačno geslo
  Given je odprt zaslon "Login"
  When uporabnik vnese napačno geslo
  Then strežnik vrne 401 in aplikacija prikaže "Napačno uporabniško ime ali geslo"
```

### US-02: Skeniranje kode predmeta

**Kot** popisovalec **želim** s kamero prebrati kodo predmeta, **da** se ID samodejno vpiše v obrazec za oznako.

**Prioriteta:** Must

```gherkin
Scenario: uspešno branje kode
  Given je prijavljen uporabnik, odprt je zaslon "Scan" in dovoljenje za kamero je odobreno
  When kamera zazna črtno ali QR kodo z vrednostjo
  Then se odpre dialog "Mark item" in polje "ID" je izpolnjeno z vrednostjo kode

Scenario: dovoljenje za kamero zavrnjeno
  Given je odprt zaslon "Scan" in dovoljenje za kamero ni odobreno
  When uporabnik ne dovoli dostopa
  Then aplikacija prikaže sporočilo "Camera permission is required to use this feature." in gumb "Grant Permission"
```

### US-03: Ročni vnos ID-ja

**Kot** popisovalec **želim** ročno vnesti ID predmeta, **da** lahko označim predmet, ki nima kode ali je koda nečitljiva.

**Prioriteta:** Must

```gherkin
Scenario: ročno odprtje obrazca
  Given je prikazan zaslon "Scan"
  When uporabnik pritisne gumb "Manual"
  Then se odpre dialog "Mark item" s praznim poljem "ID *"

Scenario: prazen ID ob shranjevanju
  Given je odprt dialog "Mark item" in polje "ID *" je prazno
  When uporabnik pritisne "Save"
  Then se pod poljem "ID *" prikaže napaka "ID cannot be empty" in oznaka se ne shrani
```

### US-04: Samodejna lokacija predmeta

**Kot** popisovalec **želim**, da se zemljepisna širina, dolžina in nadmorska višina izpolnijo z lokacijo naprave, **da** mi ni treba vnašati koordinat ročno.

**Prioriteta:** Must

```gherkin
Scenario: uspešno pridobljena lokacija
  Given je uporabnik dovolil dostop do lokacije
  When se odpre dialog "Mark item"
  Then polja "Latitude", "Longitude" in "Altitude (m)" prikažejo zadnjo znano lokacijo naprave

Scenario: lokacija ni na voljo ali dovoljenje zavrnjeno
  Given uporabnik ni dovolil dostopa do lokacije ali naprava lokacije ne more pridobiti
  When se odpre dialog "Mark item"
  Then polja ostanejo z vrednostjo 0.0 in uporabnik jih lahko vnese ročno ali izbere na zemljevidu
```

### US-05: Izbira lokacije na Google zemljevidu

**Kot** popisovalec **želim** izbrati točko na zemljevidu, **da** natančno določim lokacijo predmeta.

**Prioriteta:** Should

```gherkin
Scenario: izbira točke na zemljevidu
  Given je odprt dialog "Select Location on Map" z začetno lokacijo
  When uporabnik se dotakne točke na Google zemljevidu
  Then se postavi označevalnik in polja "Latitude" in "Longitude" se posodobijo na koordinate točke

Scenario: potrditev izbrane lokacije
  Given je na zemljevidu izbrana točka
  When uporabnik pritisne "Confirm Location"
  Then se dialog zapre in koordinate se prenesejo v obrazec "Mark item"

Scenario: zemljevid brez omrežja
  Given naprava nima povezave z omrežjem
  When uporabnik odpre dialog "Select Location on Map"
  Then se prikaže sporočilo "Ni povezave" in uporabnik lahko vnese koordinate ročno
```

### US-06: Shranjevanje oznake predmeta

**Kot** popisovalec **želim** shraniti oznako predmeta na strežnik, **da** je predmet popisan in dostopen drugim.

**Prioriteta:** Must

```gherkin
Scenario: uspešno shranjevanje
  Given sta polji "Name *" in "ID *" izpolnjeni in uporabnik je prijavljen
  When uporabnik pritisne "Save"
  Then aplikacija pošlje zahtevo POST /api/items, strežnik vrne 201, prikaže se sporočilo "Item '<ime>' marked successfully!" in aplikacija se vrne na zaslon "Scan"

Scenario: prazno ime ob shranjevanju
  Given je polje "Name *" prazno
  When uporabnik pritisne "Save"
  Then se pod poljem prikaže napaka "Name cannot be empty" in zahteva se ne pošlje

Scenario: strežnik ni dosegljiv
  Given naprava nima povezave ali strežnik ne odgovori v 10 s
  When uporabnik pritisne "Save"
  Then se prikaže "Ni povezave s strežnikom", dialog ostane odprt in vneseni podatki se ohranijo
```

### US-07: Hitro posodabljanje lokacije

**Kot** popisovalec **želim** ponovno skenirati že popisan predmet in mu hitro posodobiti lokacijo, **da** vidim, kje je predmet zdaj, brez ponovnega vnosa vseh podatkov.

**Prioriteta:** Should

```gherkin
Scenario: uspešno posodobitev lokacije
  Given je uporabnik prijavljen in je odprt zaslon "Quick update"
  When kamera prebere kodo predmeta, ki je že shranjen na strežniku
  Then aplikacija pošlje PATCH /api/items/{id}/location z GNSS lokacijo, strežnik posodobi lokacijo in čas zadnjega vnosa, kamera ostane aktivna

Scenario: predmet ni shranjen
  Given je odprt zaslon "Quick update"
  When kamera prebere kodo, ki ni shranjena na strežniku
  Then se prikaže sporočilo "Predmet ni najden" in ponudi se odprtje obrazca "Mark item"
```

### US-08: Iskanje predmetov

**Kot** popisovalec **želim** poiskati predmet po imenu, **da** najdem izgubljen predmet.

**Prioriteta:** Should

```gherkin
Scenario: iskanje obstoječega predmeta
  Given so na strežniku shranjeni predmeti in je odprt zaslon "Search"
  When uporabnik vnese del imena v iskalno polje
  Then se prikaže seznam predmetov, katerih ime vsebuje vnos (GET /api/items?name=...)

Scenario: prikaz podrobnosti
  Given je prikazan seznam rezultatov
  When uporabnik pritisne element na seznamu
  Then se prikažejo ID, ime, zemljepisna širina, dolžina, nadmorska višina, komentar in čas zadnjega vnosa

Scenario: iskanje brez rezultatov
  Given je odprt zaslon "Search"
  When uporabnik vnese niz, ki ne ustreza nobenemu predmetu
  Then se prikaže sporočilo "Ni najdenih predmetov"

Scenario: strežnik ni dosegljiv
  Given naprava nima povezave s strežnikom
  When uporabnik išče
  Then se prikaže "Ni povezave s strežnikom" in iskalno polje ohrani vnos
```

### US-09: Brisanje predmeta

**Kot** popisovalec **želim** s skeniranjem izbrisati predmet, **da** odstranim odpisano ali napačno oznako.

**Prioriteta:** Should

```gherkin
Scenario: brisanje predmeta
  Given je uporabnik prijavljen in je odprt zaslon "Delete"
  When kamera prebere kodo predmeta in uporabnik potrdi brisanje
  Then aplikacija pošlje DELETE /api/items/{id}, strežnik vrne 204, predmet in vsi njegovi vnosi se izbrišejo in predmet ni več prikazan v iskanju

Scenario: preklic brisanja
  Given je prikazano potrditveno okno za brisanje
  When uporabnik pritisne "Cancel"
  Then predmet ostane aktiven in zahteva DELETE se ne pošlje
```

### Won't (zavestno izpuščeno)

- Delo brez povezave: oznake se shranjujejo samo na strežnik, zato za popis potrebujemo omrežje.
- Registracija uporabnikov v aplikaciji: uporabniki se ustvarijo na strežniku.
- Uvoz in izvoz (CSV, Excel)

---

## 3. Nefunkcionalne zahteve

| Oznaka | Kategorija                     | Zahteva                                                                                                                        | Kako preverimo                                                                                            |
| ------ | ------------------------------ | ------------------------------------------------------------------------------------------------------------------------------ | --------------------------------------------------------------------------------------------------------- |
| NFR-01 | Zmogljivost                    | Od trenutka, ko kamera vidi kodo, do odprtja dialoga "Mark item" največ 2 s na napravi z Androidom 13 pri dobri osvetlitvi.    | Ročno merjenje s štoparico na 10 branjih.                                                                 |
| NFR-02 | Varnost (MASVS-NETWORK)        | Vsa komunikacija s strežnikom poteka prek HTTPS (TLS 1.2 ali novejši); čisti tekst ni dovoljen (`usesCleartextTraffic=false`). | Pregled omrežne konfiguracije in Wireshark/Charles proxy med testom.                                      |
| NFR-04 | Varnost (MASVS-STORAGE)        | Žeton je shranjen v `EncryptedSharedPreferences`; geslo se ne shrani na napravo.                                               | Pregled koda in analiza datotek aplikacije na napravi (`adb backup` brez dostopa do šifriranih podatkov). |
| NFR-05 | Varnost (MASVS-PRIVACY)        | Lokacija se zahteva samo ob odprtju dialoga "Mark item", ne ob zagonu aplikacije.                                              | Pregled poteka dovoljenj med zagonom in odprtjem dialoga.                                                 |
| NFR-06 | Zmogljivost (omrežje)          | Zahteve do strežnika se prekinejo po 10 s; seznam 100 predmetov se prikaže v manj kot 2 s pri dobrem omrežju.                  | Merjenje na emulatorju z omrežnim profilom "Good 3G" in lokalnim strežnikom.                              |
| NFR-07 | Dostopnost                     | Vse dotikalne površine so velike vsaj 48 × 48 dp; ikone imajo opis (`contentDescription`).                                     | Accessibility Scanner na emulatorju, brez kritičnih napak.                                                |
| NFR-08 | Združljivost                   | Najnižja različica Androida: 8.1 (API 27); ciljna različica: Android 17 (API 37).                                              | Namestitev na emulator API 27 in API 37.                                                                  |
| NFR-09 | Zanesljivost                   | Ob napaki omrežja ali 5xx odgovoru aplikacija prikaže sporočilo in ohrani vnešene podatke.                                     | Ročni test z izklopljenim strežnikom in z zaustavitvijo omrežja na napravi.                               |
| NFR-10 | Varnost (MASVS-AUTH, strežnik) | Gesla se v bazi shranjujejo kot Argon2id zgoščena z unikatno soljo; gesla v čistem tekstu ni nikjer.                           | Pregled zapisa v tabeli uporabnikov po registraciji ter pregled konfiguracije strežnika.                  |

### 3.1 Osebni podatki in dovoljenja

| Podatek ali dovoljenje                     | Zakaj ga potrebujemo                            | Kdaj ga zahtevamo                                           | Kje je shranjen                                   |
| ------------------------------------------ | ----------------------------------------------- | ----------------------------------------------------------- | ------------------------------------------------- |
| Kamera (`CAMERA`)                          | Branje kod predmetov                            | Ob pritisku na gumb "Grant Permission" na zaslonu "Scan"    | Ni shranjen (samo sistemsko dovoljenje)           |
| Natančna lokacija (`ACCESS_FINE_LOCATION`) | Samodejno izpolnjevanje koordinat in višine     | Ob odprtju dialoga "Mark item" ali "Select Location on Map" | Ni shranjen (samo sistemsko dovoljenje)           |
| Pribl. lokacija (`ACCESS_COARSE_LOCATION`) | Enako kot zgoraj, manj natančno                 | Enako kot zgoraj                                            | Ni shranjen (samo sistemsko dovoljenje)           |
| Internet (`INTERNET`)                      | Komunikacija s strežnikom in Google zemljevidom | Ob namestitvi (normalno dovoljenje)                         | Ni shranjen (samo sistemsko dovoljenje)           |
| Uporabniško ime, JWT žeton                 | Prijava in zavarovan dostop do API-ja           | Ob prijavi                                                  | `EncryptedSharedPreferences` na napravi           |
| Ime, ID, koordinate, komentar predmeta     | Opis predmeta                                   | Vnese uporabnik v dialogu "Mark item"                       | Na strežniku (PostgreSQL, tabeli PREDMET in VNOS) |

Če uporabnik lokacijo zavrne, se zahteva ponovi ob naslednjem odprtju dialoga "Mark item"; polja ostanejo z 0.0 in jih uporabnik lahko izpolni ročno ali z izbiro na zemljevidu.

---

## 4. Uporabniški vmesnik

### 4.1 Tok zaslonov

```mermaid
flowchart LR
    L[Login] -->|uspešna prijava| S[Scan]
    S -->|prebrana koda, nova| D[Dialog Mark item]
    S -->|navigacijska vrstica / prebrana koda, obstoječa| Q[Quick update]
    S -->|Manual| D
    D -->|Select on Map| M[Zaslon Select Location]
    M -->|Confirm Location| D
    D -->|Save| S
    D -->|Cancel| S
    S -.->|navigacijska vrstica| SE[Search]
    S -.->|navigacijska vrstica| DE[Delete]
```

### 4.2 Zasloni

Skic zaslonov še ni, zato so spodaj tekstovne skice.

#### Login

```text
+----------------------------------+
|           Zalogovnik             |
|  [ Uporabniško ime             ] |
|  [ Geslo                       ] |
|           [   Sign in   ]        |
+----------------------------------+
```

Prijavni zaslon. Ob uspehu shrani žeton in odpre zaslon "Scan". **Pokriva:** US-01

#### Scan (zaslon s kamero)

```text
+----------------------------------+
|                                  |
|        [ pregled kamere ]        |
|                                  |
|                         [Manual] |
+----------------------------------+
| Scan | Search | Quick U. | Delete|
```

Zaslon prikaže pregled zadnje kamere čez celoten zaslon. Ob prebrani kodi se odpre dialog "Mark item" (nov predmet) ali "Quick update" (obstoječ predmet) in skeniranje se začasno ustavi. Gumb "Manual" v spodnjem desnem kotu odpre prazen obrazec. **Pokriva:** US-02, US-03, US-07, US-09

#### Dialog "Mark item"

```text
+----------------------------------+
| Mark item                        |
| [Name *                       ]  |
| [ID *                         ]  |
| +------------------------------+ |
| | Location (Longitude & Alt.)  | |
| | [Longitude] [Altitude (m)]   | |
| | [Current Position] [Select on Map] |
| +------------------------------+ |
| [Comments (Optional)          ]  |
|                  [Cancel] [Save] |
+----------------------------------+
```

Obrazec za vnos oznake predmeta. Polji "Name" in "ID" sta obvezni. **Pokriva:** US-03, US-04, US-05, US-06

#### Zaslon "Select Location on Map"

Google zemljevid čez celoten zaslon z označevalnikom na izbrani točki in gumbom "Confirm Location". Nad zemljevidom so prikazane koordinate. **Pokriva:** US-05

#### Quick update (podoben kot Scan)

Kamera ostane aktivna. Po branju obstoječe kode se na dnu prikaže kartica s potrditvijo posodobitve lokacije in časom zadnjega vnosa. **Pokriva:** US-07

#### Search

```text
+----------------------------------+
| [ Išči po imenu...            ] |
| ------------------------------- |
| Stol pisarniški     ID: 12345   |
| Prenosnik Dell      ID: 98765   |
+----------------------------------+
| Scan | Search | Quick U. | Delete|
```

Iskalno polje in seznam rezultatov. Pritisk na element odpre podrobnosti (ID, ime, širina, dolžina, višina, komentar, čas zadnjega vnosa). **Pokriva:** US-08

#### Delete

Zaslon s kamero, ki po branju kode prikaže potrditveno okno "Izbriši predmet?" z gumboma "Delete" in "Cancel". **Pokriva:** US-09

---

## 5. Arhitektura

### 5.1 Kontekst (C4, raven 1)

```mermaid
flowchart TB
    U([Popisovalec]) -->|skenira kodo, vnaša podatke| APP[Zalogovnik<br/>Android aplikacija]
    APP -->|HTTPS / JSON, Bearer žeton| API[Zalogovnik API<br/>zaledje]
    APP -->|prikaz zemljevida| GMS[Google Maps SDK]
    APP -->|GNSS lokacija| GPS[Google Play Services<br/>Location]
    APP -->|prepoznava kod| MLK[ML Kit Barcode Scanning<br/>na napravi]
    API -->|shranjevanje| DB[(Podatkovna baza)]
```

### 5.2 Vsebniki (C4, raven 2)

Sistem ima dva vsebnika: mobilno aplikacijo in zaledni API s podatkovno bazo. Zaledje je v oblaku in dostopno prek TLS.

```mermaid
flowchart LR
    APP[Android aplikacija<br/>Kotlin + Compose] -->|HTTPS, Bearer JWT| SRV[Zaledni API<br/>REST, Ktor/Spring]
    APP -->|SDK| GMAPS[Google Maps Platform]
    APP -->|ML Kit, CameraX| DEV[Kamera in senzorji naprave]
    SRV -->|SQL, TLS| DB[(PostgreSQL)]
    SRV -->|Argon2id| AUTH[Modul za prijavo]
```

### 5.3 Plasti aplikacije

Aplikacija je razdeljena na uporabniški vmesnik, ViewModel (stanje zaslona), repozitorij in vir podatkov (oddaljeni API). Stanje zaslona je v ViewModelih, ki jih uporablja Compose.

- **Uporabniški vmesnik:** Jetpack Compose, Material 3 in `NavigationSuiteScaffold` (`MainActivity.kt`, `CameraPreviewScreen.kt`, `MarkItemDialog.kt`, `MapSelectionDialog.kt`).
- **ViewModel:** stanje za prijavo, skeniranje, iskanje in brisanje (`StateFlow`).
- **Repozitorij:** `ItemRepository` in `AuthRepository`; sprejemata klice iz ViewModelov in skrivata podrobnosti omrežja.
- **Oddaljeni vir:** Retrofit + OkHttp z avtentikacijskim interceptorjem (Bearer žeton) in `EncryptedSharedPreferences` za žeton.
- **Kamera in skeniranje:** CameraX (`camera-camera2`, `camera-lifecycle`, `camera-view`) in ML Kit Barcode Scanning.
- **Lokacija:** Google Play Services Location (`FusedLocationProviderClient`), zemljevid Google Maps SDK (Maps Compose).
- **Model:** `MarkItemData` (`model/MarkItemData.kt`) in DTO-ji za API.

```mermaid
flowchart LR
    UI[Zasloni in dialogi<br/>Compose] --> VM[ViewModel<br/>StateFlow]
    VM --> R[Repozitorij]
    R --> RM[Retrofit + OkHttp<br/>Bearer interceptor]
    R --> SP[(EncryptedSharedPreferences<br/>žeton)]
    UI --> CAM[CameraX + ML Kit]
    UI --> LOC[Play Services Location]
    UI --> MAP[Google Maps SDK]
    RM -->|HTTPS| API[(Zaledni API)]
```

---

## 6. Podatkovni model

Zaledje hrani tri tabele: `UPORABNIK` za prijavo, `PREDMET` za opis predmeta in `VNOS` za zgodovino vnosov. Vsak vnos v tabeli `VNOS` se nanaša na en predmet in na uporabnika, ki ga je naredil. Ob izbrisu predmeta v aplikaciji se pobrišejo vsi njegovi vnosi v tabeli `VNOS`, vnos `predmet` pa ostane nedotaknjen.

```mermaid
erDiagram
    UPORABNIK ||--o{ VNOS : "naredi"
    PREDMET ||--o{ VNOS : "ima"
    UPORABNIK {
        uuid id PK
        string username UK
        string password_hash
        string salt
        datetime created_at
    }
    PREDMET {
        string id PK
        string opis
        string komentar
    }
    VNOS {
        uuid id PK
        string predmet_id FK
        uuid uporabnik_id FK
        string opis
        string komentar
        datetime cas
        double lat
        double lon
    }
```

### UPORABNIK

| Atribut         | Tip      | Obvezen | Opis                               |
| --------------- | -------- | ------- | ---------------------------------- |
| `id`            | uuid     | da      | Enolični identifikator uporabnika. |
| `username`      | string   | da      | Uporabniško ime, edinstveno.       |
| `password_hash` | string   | da      | Argon2id zgoščena vrednost gesla.  |
| `salt`          | string   | da      | Unikatna sol za zgoščevanje gesla. |
| `created_at`    | datetime | da      | Čas ustvarjanja računa.            |

### PREDMET

| Atribut    | Tip    | Obvezen | Opis                                                |
| ---------- | ------ | ------- | --------------------------------------------------- |
| `id`       | string | da      | Enolična oznaka predmeta iz kode ali ročnega vnosa. |
| `opis`     | string | da      | Opis predmeta.                                      |
| `komentar` | string | ne      | Prost komentar k predmetu.                          |

### VNOS

| Atribut        | Tip      | Obvezen | Opis                                               |
| -------------- | -------- | ------- | -------------------------------------------------- |
| `id`           | uuid     | da      | Enolični identifikator vnosa.                      |
| `predmet_id`   | string   | da      | Tuji ključ na predmet, na katerega se vnos nanaša. |
| `uporabnik_id` | uuid     | da      | Tuji ključ na uporabnika, ki je vnos naredil.      |
| `opis`         | string   | da      | Opis predmeta ob času vnosa.                       |
| `komentar`     | string   | ne      | Komentar ob času vnosa.                            |
| `cas`          | datetime | da      | Čas vnosa v strežniški uri (UTC).                  |
| `lat`          | double   | ne      | Lokacija vnosa (zemljepisna širina)                |
| `lon`          | double   | ne      | Lokacija vnosa (zemljepisna višina)                |

**Hramba:** na strežniku v relacijski bazi (PostgreSQL). Izbris predmeta v aplikaciji pobriše predmet in vse njegove vnose v tabeli `VNOS`. Vnosov uporabnik ne more urejati ali brisati posamezno.

---

## 7. Zunanji vmesniki

### 7.1 Zalogovnik API (zaledje)

|                   |                                                                                        |
| ----------------- | -------------------------------------------------------------------------------------- |
| **Namen**         | Prijava, shranjevanje, iskanje, posodabljanje lokacije in brisanje predmetov           |
| **Dokumentacija** | `docs/openapi.yaml` (v repozitoriju)                                                   |
| **Avtentikacija** | Uporabniško ime in geslo za `POST /api/auth/login`, nato Bearer JWT (veljavnost 12 ur) |
| **Omejitve**      | Zahteve potekajo po HTTPS; največ 10 s na zahtevo                                      |

**Zahteva (prijava):**

```http
POST https://api.zalogovnik.example/api/auth/login
Content-Type: application/json
```

```json
{
  "username": "popisovalec1",
  "password": "********"
}
```

**Odgovor** (samo polja, ki jih uporabljamo):

```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "expiresIn": 43200
}
```

**Zahteva (shranjevanje predmeta):**

```http
POST https://api.zalogovnik.example/api/items
Authorization: Bearer eyJhbGciOiJIUzI1NiJ9...
Content-Type: application/json
```

```json
{
  "id": "5901234123457",
  "name": "Prenosnik Dell",
  "latitude": 46.05123,
  "longitude": 14.50512,
  "altitude": 299.4,
  "comments": "Pisarna 3"
}
```

**Odgovor:** `201 Created` z objektom predmeta.

**Napake:** `400` neveljavni podatki (aplikacija prikaže napako pod poljem), `401` neveljaven ali potekel žeton (aplikacija preusmeri na prijavo), `404` predmet ne obstaja, `409` ID že obstaja, `5xx` ali prekinitev zahteve (aplikacija prikaže "Ni povezave s strežnikom" in ohrani vnos).

### 7.2 Google Maps SDK

|                   |                                                                               |
| ----------------- | ----------------------------------------------------------------------------- |
| **Namen**         | Prikaz interaktivnega zemljevida in izbira točke za lokacijo predmeta         |
| **Dokumentacija** | https://developers.google.com/maps/documentation/android-sdk                  |
| **Avtentikacija** | API ključ Google Maps Platform v manifestu (`com.google.android.geo.API_KEY`) |
| **Omejitve**      | Potrebna internetna povezava; uporaba je omejena s kvoto Google Cloud         |

**Napake:** če zemljevid ni naložen, se prikaže sporočilo "Zemljevid ni na voljo", uporabnik pa lahko koordinate vnese ročno.

### 7.3 Google Play Services: lokacija

|                   |                                                                                                             |
| ----------------- | ----------------------------------------------------------------------------------------------------------- |
| **Namen**         | Pridobitev zadnje znane lokacije in trenutne lokacije za polja širine, dolžine in višine                    |
| **Dokumentacija** | https://developers.google.com/android/reference/com/google/android/gms/location/FusedLocationProviderClient |
| **Avtentikacija** | ni (dovoljenja v sistemu Android)                                                                           |
| **Omejitve**      | Odvisna od storitev Google na napravi in od GPS/omrežne lokacije                                            |

**Napake:** če `lastLocation` vrne `null`, aplikacija zahteva `getCurrentLocation` s prioriteto `PRIORITY_HIGH_ACCURACY`. Če tudi ta ne vrne lokacije ali pride do izjeme, se polja ne spremenijo in uporabnik jih lahko izpolni ročno.

### 7.4 ML Kit Barcode Scanning

|                   |                                                              |
| ----------------- | ------------------------------------------------------------ |
| **Namen**         | Prepoznava črtnih in QR kod v sliki kamere                   |
| **Dokumentacija** | https://developers.google.com/ml-kit/vision/barcode-scanning |
| **Avtentikacija** | ni; model deluje na napravi brez omrežja                     |
| **Omejitve**      | Obdelava je sekvenčna: ena slika naenkrat (`isProcessing`)   |

**Napake:** če slika ali vrednost kode manjka ali je prazna, se zazna ni in skeniranje se nadaljuje. Napake obdelave se ne prikažejo uporabniku.

### API-ji naprave

| API                      | Dovoljenje                                       | Za kaj                                                                    |
| ------------------------ | ------------------------------------------------ | ------------------------------------------------------------------------- |
| Kamera (CameraX)         | `CAMERA`                                         | Pregled kamere in branje kod na zaslonih "Scan", "Quick update", "Delete" |
| Lokacija (Play Services) | `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION` | Zadnja znana in trenutna lokacija v obrazcu in pri hitrem posodabljanju   |
| Internet                 | `INTERNET`                                       | Zahteve do zaledja in Google Maps                                         |

---

## 8. Dinamika

### 8.1 Shranjevanje oznake predmeta

Oddaljeni potek: shranjevanje oznake z Bearer žetonom. Napaka omrežja in napaka strežnika sta prikazani.

```mermaid
sequenceDiagram
    actor U as Popisovalec
    participant A as Dialog Mark item
    participant S as Zaledni API
    participant DB as Podatkovna baza

    U->>A: vnese ime, komentar, pritisne Save
    A->>S: POST /api/items (Bearer JWT, HTTPS)
    S->>DB: INSERT predmet
    alt 201 Created
        DB-->>S: ok
        S-->>A: predmet shranjen
        A-->>U: sporočilo "marked successfully"
    else 400 ali 401
        S-->>A: napaka
        A-->>U: napaka pod poljem ali prijava
    else omrežje ali 5xx
        A-->>U: "Ni povezave s strežnikom", vnos ohranjen
    end
```

### 8.2 Prijava uporabnika

Oddaljeni potek: prijava z uporabniškim imenom in geslom; strežnik preveri Argon2id zgoščeno geslo.

```mermaid
sequenceDiagram
    actor U as Popisovalec
    participant L as Login
    participant S as Zaledni API
    participant K as EncryptedSharedPreferences

    U->>L: uporabniško ime in geslo
    L->>S: POST /api/auth/login (HTTPS)
    alt 200 OK
        S-->>L: JWT, expiresIn
        L->>K: shrani žeton
        L-->>U: odpri zaslon Scan
    else 401
        S-->>L: napaka
        L-->>U: "Napačno uporabniško ime ali geslo"
    end
```

### 8.3 Stanja: obrazec za oznako

```mermaid
stateDiagram-v2
    [*] --> Skeniranje
    Skeniranje --> Obrazec: koda prebrana ali Manual
    Obrazec --> Obrazec: napaka pri vnosu
    Obrazec --> Zemljevid: Select on Map
    Zemljevid --> Obrazec: Confirm ali Cancel
    Obrazec --> Shranjevanje: Save
    Shranjevanje --> Skeniranje: 201 Created
    Shranjevanje --> Obrazec: napaka omrežja ali 400
    Skeniranje --> BrezKamere: dovoljenje zavrnjeno
    BrezKamere --> Skeniranje: Grant Permission odobren
```

### 8.4 Algoritem: zaokrožitev izbrane točke

- **Vhod:** geografska širina $\varphi$ in dolžina $\lambda$ izbrane točke na Google zemljevidu (decimalne stopinje).
- **Izhod:** zemljepisna širina $\varphi'$ in dolžina $\lambda'$ (5 decimalk, v stopinjah).
- **Pravilo:** $\varphi' = \operatorname{round}_5(\varphi)$, $\lambda' = \operatorname{round}_5(\lambda)$; velja $-90 \le \varphi' \le 90$ in $-180 \le \lambda' \le 180$.
- **Robni primeri:** točka na robu zemljevida; $\lambda = \pm 180$; Confirm brez izbrane točke ohrani začetne vrednosti.
- **Primer:** $\varphi = 46.051234$, $\lambda = 14.505116$ da $\varphi' = 46.05123$, $\lambda' = 14.50512$.

---

## 9. Sledljivost

Zgodba je "narejena" šele, ko so njeni scenariji ročno preverjeni na napravi ali emulatorju.

| Zgodba | Prioriteta | Zasloni                | Preverjanje              | Stanje                   |
| ------ | ---------- | ---------------------- | ------------------------ | ------------------------ |
| US-01  | Must       | Login                  | ročni test po scenarijih | načrtovano               |
| US-02  | Must       | Scan                   | ročni test po scenarijih | delno (kamera in ML Kit) |
| US-03  | Must       | Scan, Mark item        | ročni test po scenarijih | delno (ročni vnos)       |
| US-04  | Must       | Mark item              | ročni test po scenarijih | delno (GNSS lokacija)    |
| US-05  | Should     | Select Location on Map | ročni test po scenarijih | načrtovano (Google Maps) |
| US-06  | Must       | Mark item              | ročni test po scenarijih | načrtovano (API)         |
| US-07  | Should     | Quick update           | ročni test po scenarijih | načrtovano               |
| US-08  | Should     | Search                 | ročni test po scenarijih | načrtovano               |
| US-09  | Should     | Delete                 | ročni test po scenarijih | načrtovano               |

---

## 10. Zgodovina sprememb

| Različica | Datum         | Spremembe                                         |
| --------- | ------------- | ------------------------------------------------- |
| 0.1       | 19. Nov. 2026 | Prva vizualna zasnova aplikacije in dokumentacija |