# Parkolási napló – Programozási környezetek beadandók

Két beadandó ugyanarra a témára: egy kiszálló szerviztechnikus munkahelyi parkolásainak nyilvántartása.
Rögzíti, melyik autó hol és mettől meddig parkolt, kiszámolja a díjat, és havi összesítést készít CSV-ben.

| | [Java – konzolos alkalmazás](java-console/) | [WPF – asztali alkalmazás](WPF/) |
|---|---|---|
| **Nyelv, keretrendszer** | Java 21, Maven | C#, .NET 10, WPF |
| **Fókusz** | osztályok, öröklődés, kollekciók | XAML, adatkötés, MVVM |
| **Parkolástípusok** | utcai (zónás) és parkolóházas, eltérő díjszámítással | zónás parkolás |
| **Adattárolás** | memóriában | JSON fájl (`%AppData%`) |
| **Export** | havi CSV jelentés | havi CSV elszámolás |
| **Tesztek** | JUnit 5 – 58 teszt | MSTest – 52 teszt |
| **Részletes leírás** | [java-console/README.md](java-console/README.md) | [WPF/README.md](WPF/README.md) |

## Gyors indítás

**Java** (bármely rendszeren, JDK 21 és Maven kell):

```bash
cd java-console
mvn -q compile exec:java   # alkalmazás
mvn test                   # tesztek
```

IntelliJ IDEA-ban: *File → Open* → `java-console/pom.xml`, majd a `hu.parking.Main` futtatása.

**WPF** (csak Windows, .NET 10 SDK kell):

```powershell
cd WPF
dotnet run --project ParkingApp   # alkalmazás
dotnet test                       # tesztek
```

Visual Studióban: `WPF/ParkingApp.slnx` megnyitása, indító projekt: `ParkingApp`.

## Közös üzleti szabályok

- **Rendszám:** `ABC-123` (régi) vagy `AA-BC-123` (új) formátum; a kisbetűt és a szóközöket a program javítja.
- **Egy autó – egy aktív parkolás:** amíg egy parkolás nincs lezárva, ugyanarra a rendszámra nem indítható új.
- **Időpontok:** `ÓÓ:PP` formában; a kezdés nem lehet a jövőben, a befejezés a kezdés után kell legyen.
- **Díj:** minden megkezdett egység teljes egységnek számít (utcai parkolásnál 15 perc, a Java parkolóháznál 1 óra, napi maximummal).
- **Havi összesítés:** a parkolás a kezdés hónapjához tartozik, és csak a lezárt parkolások számítanak.
- **CSV:** `;` elválasztó és UTF-8 BOM, így a magyar Excel helyesen nyitja meg.
- A zónák és díjak példaértékek, nem valós tarifák.

## Mappaszerkezet

```
java_ekke/
├─ java-console/          Java konzolos alkalmazás
│  ├─ pom.xml
│  └─ src/
│     ├─ main/java/hu/parking/   model, container, logic, export, ui
│     └─ test/java/hu/parking/   JUnit 5 tesztek
└─ WPF/                   WPF asztali alkalmazás
   ├─ ParkingApp.slnx
   ├─ ParkingApp/              Models, ViewModels, Services, Core, MainWindow.xaml
   └─ ParkingApp.Tests/        MSTest tesztek
```
