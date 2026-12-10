# ParkingApp – munkahelyi parkolások nyilvántartása

WPF asztali alkalmazás (Programozási környezetek beadandó).
A terepen dolgozó szerviztechnikus kiválasztja az autót (rendszám) és a zónát, elindítja a parkolást, és induláskor lezárja.
Az alkalmazás kiszámolja az időtartamot és a költséget, a hónap végén pedig CSV költségelszámolást készít.

## Követelmények

- Windows
- .NET 10 SDK
- Visual Studio 2026 / Visual Studio 2022 17.13+ vagy Rider (a `.slnx` megoldásfájl miatt)

## Futtatás

A `WPF/` mappából:

```powershell
dotnet build
dotnet run --project ParkingApp
dotnet test
```

Visual Studióban: `ParkingApp.slnx` megnyitása, indító projekt: `ParkingApp`.

## Használat

1. Rendszám megadása (`ABC-123` vagy `AA-BC-123`), zóna kiválasztása.
2. Opcionálisan kezdési idő `ÓÓ:PP` formában (a mai napra értendő), különben a mostani idő.
3. **Parkolás indítása** – az új parkolás megjelenik a listában (aktív sor sárga hátterű).
4. Aktív parkolás kijelölése, opcionálisan befejezési idő, majd **Parkolás vége**.
5. **Törlés** – a kijelölt parkolás törlése.
6. **Havi elszámolás exportálása** – CSV a Dokumentumok mappába.

## Üzleti szabályok

- **Rendszám:** szóközök levágása, nagybetűsítés; érvényes: `ABC-123` (régi) vagy `AA-BC-123` (új).
- **Költség:** minden megkezdett 15 perc egy teljes blokk:
  `költség = ceil(perc / 15) · 15 · óradíj / 60`, egész forintra kerekítve.
  Példa: 08:00–09:20, 600 Ft/óra → 80 perc = 6 blokk = 900 Ft.
- **Ellenőrzések:** rendszám formátum, kötelező zóna, egy autónak egyszerre csak egy aktív parkolása lehet,
  időformátum, a kezdés nem lehet a jövőben, a befejezés a kezdés után kell legyen.
- **Havi összeg:** az adott hónapban kezdődött, lezárt parkolások összege.
- A zónaárak példaértékek, nem valós tarifák.

## Fájlok

| Fájl | Hely | Tartalom |
|---|---|---|
| `sessions.json` | `%AppData%\ParkingApp\` | az összes parkolás; indításkor betöltődik, minden változáskor mentődik |
| `parkolas_ÉÉÉÉ-HH.csv` | Dokumentumok | havi elszámolás: `;` elválasztó, UTF-8 BOM-mal (Excel helyesen mutatja az ékezeteket), összesen sor |

## Tesztek

`dotnet test` → **52 teszt** (MSTest), mind zöld. A `ParkingLogic` és a `SessionStorage` nem függ a WPF-től, ezért felület nélkül tesztelhető.

| Tesztosztály | Tesztek | Mit ellenőriz |
|---|---|---|
| `ParkingLogicTests` | 49 | rendszám-formátumok és normalizálás; `ÓÓ:PP` időpont; 15 perces blokkok (1, 15, 16, 80 perc) és kerekítés; indítás és lezárás összes hibaüzenete; havi összeg (csak lezárt, a kezdés hónapja számít); a CSV pontos szövege |
| `SessionStorageTests` | 3 | JSON mentés → betöltés ugyanazt adja vissza; a számolt tulajdonságok (költség, állapot) nem kerülnek a fájlba; hiányzó fájl → üres lista |

A tesztek rögzített „most” időpontot használnak, és a JSON-teszt ideiglenes fájlba ment, így a valódi `%AppData%` adatokhoz nem nyúl.

## Projekt felépítése

```
ParkingApp/
├─ Core/ObservableObject.cs      INotifyPropertyChanged alaposztály (SetProperty)
├─ Models/Zone.cs                 zóna: név, óradíj
├─ Models/ParkingSession.cs       parkolás + számolt tulajdonságok (állapot, időtartam, költség)
├─ Services/ParkingLogic.cs       ellenőrzés, költségszámítás, havi összeg, CSV (WPF nélkül)
├─ Services/SessionStorage.cs     JSON mentés / betöltés
├─ ViewModels/RelayCommand.cs     ICommand + CanExecute
├─ ViewModels/MainViewModel.cs    listák, beviteli mezők, parancsok, visszajelzés, statisztika
├─ App.xaml                       közös stílusok
└─ MainWindow.xaml(.cs)           felület; a code-behind csak a DataContextet állítja be
ParkingApp.Tests/
├─ ParkingLogicTests.cs           ellenőrzés, költség, havi összeg, CSV
└─ SessionStorageTests.cs         JSON mentés / betöltés ideiglenes fájllal
```

## A feladat követelményeinek lefedése

| Követelmény | Megvalósítás |
|---|---|
| WPF felület, XAML, layoutpanelek | `MainWindow.xaml`: Grid (űrlap, lista, alsó sáv), benne StackPanelek |
| Adatbeviteli vezérlők, visszajelzés | TextBox, ComboBox, Button, visszajelző TextBlock (zöld / piros) |
| Két témához kapcsolódó művelet | parkolás indítása, parkolás vége (+ törlés, export) |
| Adatfeldolgozó szabály | 15 perces blokkos költség, havi összeg, CSV riport |
| Listakezelés, kijelölt elemen művelet | `ObservableCollection` a DataGridben; Vége / Törlés a `SelectedSession`-ön |
| Bevitelellenőrzés | `ParkingLogic.ValidateStart` / `ValidateEnd` |
| DataContext | `MainWindow.xaml.cs`: `DataContext = new MainViewModel();` |
| Kétirányú kötés | `PlateInput`, `SelectedZone`, `StartTimeInput`, `EndTimeInput`, `SelectedSession` |
| INotifyPropertyChanged | `Core/ObservableObject` |
| ObservableCollection + ItemsSource | `Sessions` → DataGrid `ItemsSource` |
| MVVM | Models / ViewModels / Services mappák, logika nélküli code-behind |
| Extra – Command + CanExecute | `RelayCommand`; indítás csak rendszámmal és zónával, lezárás csak aktív kijelölt parkoláson |
| Extra – mezővalidáció | `INotifyDataErrorInfo` a rendszám mezőn: piros keret + tooltip |
| Extra – JSON, tesztek | `SessionStorage` (System.Text.Json), `ParkingApp.Tests` (MSTest) |

## Továbbfejlesztési lehetőségek

- Valós zóna- és tarifaadatok online API-ból
- GPS alapú zónafelismerés (mobil verzió)
- Több felhasználó, a riport közvetlen beküldése (e-mail / PDF)

A logika a `Services` és `Models` mappában van, így ezek a felület módosítása nélkül hozzáadhatók.
