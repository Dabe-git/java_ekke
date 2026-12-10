# Parkolási napló – Java konzolos beadandó

Programozási környezetek beadandó. Egy kiszálló technikus parkolásait rögzítő konzolos alkalmazás: utcai (zónás) és parkolóházas parkolás, eltérő díjszámítással. Egy tárolóosztály kezeli a parkolásokat: keresés, szűrés, havi összesítés és CSV-export.

**Témakörök:** osztályok, öröklődés, kollekciók, JUnit 5.
**Technika:** Java 21, Maven, JUnit 5 (más könyvtár nincs).

## Futtatás

**IntelliJ IDEA:** *File → Open* → `java-console/pom.xml` → *Open as Project*, majd a `hu.parking.Main` osztály futtatása (zöld ▶).

**Terminálból** (telepített Mavennel):

```bash
cd java-console
mvn -q compile exec:java   # alkalmazás indítása
mvn test                   # tesztek futtatása
```

Windows konzolon az ékezetekhez előtte: `chcp 65001`.

## Felépítés

```
src/main/java/hu/parking/
├─ Main.java                  díjszabások, napló és menü létrehozása
├─ model/
│  ├─ ParkingSession.java     ABSZTRAKT ősosztály
│  ├─ StreetParking.java      gyerekosztály: utcai parkolás zónában
│  ├─ GarageParking.java      gyerekosztály: parkolóház
│  ├─ Zone.java               zóna díjszabása (record)
│  └─ Garage.java             parkolóház díjszabása (record)
├─ container/
│  └─ ParkingLog.java         TÁROLÓOSZTÁLY
├─ logic/
│  ├─ Validator.java          rendszám, idő és hónap ellenőrzése
│  └─ ValidationException.java
├─ export/
│  └─ CsvExporter.java        havi jelentés CSV-be
└─ ui/
   └─ ConsoleMenu.java        minden beolvasás és kiírás itt van
```

## Osztálydiagram

```mermaid
classDiagram
    direction TB

    class ParkingSession {
        <<abstract>>
        -int id
        -String plate
        -LocalDateTime start
        -LocalDateTime end
        +isActive() boolean
        +getDuration() Duration
        +close(LocalDateTime end)
        +getCost() int
        +getWarning() String
        #calculateCost()* int
        +getLocationName()* String
        +getTypeName()* String
        +toString() String
    }

    class StreetParking {
        -Zone zone
        #calculateCost() int
        +isOverLimit() boolean
        +getWarning() String
    }

    class GarageParking {
        -Garage garage
        #calculateCost() int
    }

    class Zone {
        <<record>>
        String name
        int hourlyRate
        int maxMinutes
    }

    class Garage {
        <<record>>
        String name
        int hourlyRate
        int dailyMax
    }

    class ParkingLog {
        -List~ParkingSession~ sessions
        -Clock clock
        -int nextId
        +add(ParkingSession) ParkingSession
        +remove(int id)
        +findById(int id) ParkingSession
        +closeSession(int id, LocalDateTime end) ParkingSession
        +findByPlate(String) List
        +getActive() List
        +getByType(Class) List
        +getOverLimit() List
        +monthlyTotal(YearMonth) int
        +totalsByType(YearMonth) Map
        +getAll() List
    }

    class ConsoleMenu {
        -ParkingLog log
        -Scanner scanner
        +run()
    }

    class Validator {
        <<utility>>
        +normalizePlate(String)$ String
        +parseTime(String, LocalDate)$ LocalDateTime
        +parseMonth(String)$ YearMonth
    }

    class CsvExporter {
        <<utility>>
        +buildMonthlyReport(ParkingLog, YearMonth)$ String
        +save(Path, String)$
    }

    ParkingSession <|-- StreetParking
    ParkingSession <|-- GarageParking
    StreetParking --> Zone
    GarageParking --> Garage
    ParkingLog o-- "0..*" ParkingSession
    ConsoleMenu --> ParkingLog
    ConsoleMenu ..> CsvExporter
    CsvExporter ..> ParkingLog
    ParkingSession ..> Validator
```

## Díjszámítás és szabályok

| | Utcai parkolás (`StreetParking`) | Parkolóház (`GarageParking`) |
|---|---|---|
| Egység | minden megkezdett 15 perc | minden megkezdett óra |
| Díj | egységek × 15 × óradíj / 60 | teljes napok × napi max + maradék órák × óradíj (legfeljebb napi max) |
| Időkorlát | van: a zóna `maxMinutes` értéke felett `[!] Túllépés` | nincs (szándékosan) |
| Példa | 210 perc, 600 Ft/óra → 14 egység → **2100 Ft** | 9 óra, 300 Ft/óra, max 2500 Ft/nap → **2500 Ft** |

**Ellenőrzések** (hibás adatnál `ValidationException` magyar üzenettel, a program fut tovább):

- a rendszám formátuma `ABC-123` vagy `AA-BC-123` (kisbetűt és szóközt a program javít)
- egy rendszámhoz egyszerre csak egy aktív parkolás tartozhat
- a kezdés és a befejezés nem lehet a jövőben
- a befejezésnek a kezdés után kell lennie, és egy parkolás csak egyszer zárható le
- ismeretlen azonosító, hibás időpont (`ÓÓ:PP`), hónap (`ÉÉÉÉ-HH`) vagy menüpont esetén hibaüzenet

**Megjegyzések:**

- A havi összesítésben a parkolás a **kezdés hónapjához** tartozik, és csak a lezárt parkolások számítanak.
- Az „Enter = most” időpont percre kerekítve kerül rögzítésre, mert a díjszámítás egész percekkel dolgozik.
- A CSV-export `;` elválasztót és UTF-8 BOM-ot használ, így a magyar Excel jól nyitja meg. A fájl neve `parkolas-ÉÉÉÉ-HH.csv`.

## Menü

```
=== Parkolási napló ===
1. Utcai parkolás indítása
2. Parkolóházas parkolás indítása
3. Parkolás lezárása
4. Összes parkolás listázása
5. Aktív parkolások
6. Keresés rendszám szerint
7. Szűrés típus szerint
8. Időkorlát-túllépések
9. Parkolás törlése
10. Havi összesítés
11. Havi jelentés exportálása (CSV)
0. Kilépés
```

## Tesztek

`mvn test` → **58 teszt**, mind zöld.

| Tesztosztály | Tesztek | Mit ellenőriz |
|---|---|---|
| `ValidatorTest` | 20 | rendszám-formátumok és normalizálás, időpont és hónap feldolgozása |
| `StreetParkingTest` | 13 | 15 perces egységek (1, 15, 16, 80, 210 perc), túllépés 180/181 percnél, lezárási szabályok |
| `GarageParkingTest` | 8 | megkezdett órák, napi maximum, több napos parkolás, nincs túllépés-figyelmeztetés |
| `ParkingLogTest` | 14 | azonosítók, egy aktív parkolás rendszámonként, jövőbeli idő, keresés és szűrés, havi összeg, csak olvasható lista |
| `CsvExporterTest` | 3 | a jelentés pontos szövege, üres hónap, BOM a fájl elején |

A `ParkingLogTest` rögzített órát (`Clock.fixed(...)`) használ, így a „most” minden futtatáskor ugyanaz.

## Bemutató forgatókönyv

09:30 után futtatható (a kezdés és a befejezés nem lehet a jövőben).

1. `1` → `abc-123` → zóna `1` → `06:00` → rögzítve `ABC-123` néven
2. `1` → `ABC-123` → hiba: már van aktív parkolása
3. `1` → `ABC123` → formátumhiba; a menüben `x` → hiba, a program fut tovább
4. `2` → `AA-BC-123` → parkolóház `2` (Debrecen) → `00:30`
5. `3` → `1` → `09:30` → 3 ó 30 p, 2100 Ft, túllépés-figyelmeztetés
6. `3` → `2` → `09:30` → 9 ó, a napi maximum miatt 2500 Ft
7. `7` (típus szerint) és `8` (túllépések)
8. `10` → Enter → összesen 4600 Ft, típusonként bontva, 1 túllépés
9. `11` → Enter → CSV mentése, megnyitás Excelben
10. `mvn test` → minden teszt zöld

## Bemutató jegyzet – mit kell tudni elmagyarázni

**Osztályhierarchia.** A `ParkingSession` absztrakt, mert „általános” parkolás nem létezik, csak utcai vagy parkolóházas. Az ősben van minden, ami közös: rendszám, kezdés, befejezés, `close()`, `getDuration()`, `getCost()`, `toString()`. A gyerekek csak azt írják felül, ami tényleg eltér: a díjszámítást (`calculateCost()`), a helyszín nevét és a típus nevét.

**Miben különbözik a két gyerekosztály.** Más a díjmodell (15 perces egységek, illetve megkezdett órák napi maximummal), és csak az utcai parkolásnak van időkorlátja (`isOverLimit()`). A `getWarning()` az ősben üres szöveget ad vissza; a `StreetParking` felülírja, így a lista az ős `toString()` metódusával jelzi a túllépést, anélkül hogy az ős tudna az utcai parkolásról.

**Polimorfizmus.** A `ParkingLog.monthlyTotal()` minden lezárt parkolásra meghívja a `getCost()`-ot, és nem kérdezi meg a típusát: futás közben dől el, melyik `calculateCost()` fut le. Ugyanígy a `closeSession()` bármelyik típust lezárja.

**Egységbezárás.** A mezők `private`-ok. Az állapotot csak a `close()` változtathatja, és az ellenőriz (nem zárható le kétszer, a befejezés a kezdés után van). A `getAll()` `List.copyOf` másolatot ad, így kívülről nem lehet a listát módosítani (ezt teszt is ellenőrzi). A `calculateCost()` `protected`, mert csak a `getCost()` hívja.

**A tárolóosztály.** A `ParkingLog` egy `ArrayList<ParkingSession>`-ben tárol. Hozzáadáskor azonosítót ad, és ellenőrzi a szabályokat (jövőbeli kezdés, egy aktív parkolás rendszámonként). Keresés és szűrés streamekkel (`filter`) történik, az összesítés `mapToInt(...).sum()`, a típusonkénti bontás egy `Map<String, Integer>`.

**Tesztelés.** Mindkét gyerekosztálynak saját tesztosztálya van a díjszabályokra, a határesetekkel (15/16 perc, 180/181 perc, 24/26 óra). A `ParkingLog` a konstruktorban kap egy `Clock`-ot: a program a rendszerórát adja át, a teszt egy rögzített időpontot. Így a „nem lehet a jövőben” szabály megbízhatóan tesztelhető.

**Rétegek.** Minden beolvasás és kiírás a `ConsoleMenu`-ben van; a modell és a tároló nem ír a konzolra, csak kivételt dob. A menü elkapja a `ValidationException`-t, kiírja az üzenetet, és újra a menüt mutatja, ezért a program nem áll le hibás adatra.
