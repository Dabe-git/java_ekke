# WPF-beadandó
**Programozási környezetek | Feladat**

Készítsen egy saját témájú WPF asztali alkalmazást, amely grafikus felületen fogad adatokat, több adatobjektumot kezel listában, és a választott témához kapcsolódó műveleteket végez. Elegendő egy főablak és néhány adattulajdonság; a cél a WPF-technológia használatának bemutatása.

Az órai útmutatók és segédosztályaik felhasználhatók, a megoldást a választott témához kell igazítani. A WPF 01-03 anyaga a kötelező törzsanyag.

## Kötelező törzsanyag: WPF 01-03

### Alapfunkciók
* **WPF-felület, XAML:** Működő főablak. Áttekinthető elrendezés layoutpanelekkel.
* **Vezérlők:** Adatbeviteli vezérlők. Műveletindítás és eredmény vagy visszajelzés megjelenítése.
* **Alkalmazáslogika:** Két, a témához kapcsolódó művelet. Adatfeldolgozó szabály vagy számítás.
* **Listakezelés:** Több adatobjektum tárolása és megjelenítése. Kijelölt elemen végzett művelet.
* **Bevitelellenőrzés:** Hibás vagy hiányzó adat felismerése. Érthető visszajelzés.
* **Bemutatás:** Az elkészített funkciók bemutatása. A saját kód és a felület működésének magyarázata.

### Adatkötés és MVVM-alapok (WPF 03)
* **Adatkötés:** DataContext beállítása. Működő megjelenítési kötés. Kétirányú adatkötés beviteli mezőnél.
* **Változásértesítés:** INotifyPropertyChanged használata. Az adatváltozás ténylegesen frissíti a felületet.
* **Kötött gyűjtemény:** ObservableCollection és ItemsSource használata. Hozzáadáskor vagy törléskor automatikusan frissülő lista.
* **MVVM-alapok:** Külön modell vagy számítási osztály és ViewModel; az adatkezelési vagy számítási logika elkülül a felülettől.

---

## Leadás és választható részek

### WPF 04 - választható extra
* **Command:** Működő, kötött command. Érdemi CanExecute feltétel.
* **Mezővalidáció:** Mezőnkénti validáció. A hibához kötött felületi visszajelzés.

### WPF 05 - ajánlott elmélyítés
A komplex alkalmazás, a JSON-mentés és a unit tesztek további gyakorlási lehetőségek. Nem kötelezők.

A teljes, megnyitható projektet kell leadni, majd röviden bemutatni az alkalmazást és megmagyarázni a felhasznált WPF-megoldásokat.

**Témaötletek:** könyvnyilvántartó, feladatkezelő, bolt, autókereskedés, költségkövető.

### Segédlet: mit hol talál?
* **WPF 01 - törzsanyag (Első alkalmazás):** Projektlétrehozás, XAML, alapvezérlők, eseménykezelés, számítás és bevitelellenőrzés.
* **WPF 02 - törzsanyag (Layoutok, vezérlők és stílusok):** Layoutpanelek, összetettebb felület, listamegjelenítés, kijelölt elem törlése, erőforrások és stílusok.
* **WPF 03 - törzsanyag (Data Binding és MVVM-alapok):** DataContext, egy- és kétirányú adatkötés, INotifyPropertyChanged, ObservableCollection, ItemsSource és külön ViewModel.
* **WPF 04 - extra (Commandok és validáció):** ICommand, RelayCommand, CanExecute, mezőnkénti validáció és a felületi logika szétválasztása.
* **WPF 05 - elmélyítés (Feladatkezelő, JSON és tesztek):** Adatobjektumok kezelése, hozzáadás, módosítás, törlés, keresés, JSON-mentés és betöltés, MSTest unit tesztek, hibás bemenetek és határértékek.

Az útmutatók mintamegoldásai kiindulópontot adnak.
