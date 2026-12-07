using System.Collections;
using System.Collections.ObjectModel;
using System.ComponentModel;
using System.IO;
using System.Text.Json;
using ParkingApp.Core;
using ParkingApp.Models;
using ParkingApp.Services;

namespace ParkingApp.ViewModels;

public class MainViewModel : ObservableObject, INotifyDataErrorInfo
{
    private string _plateInput = "";
    private Zone? _selectedZone;
    private string _startTimeInput = "";
    private string _endTimeInput = "";
    private ParkingSession? _selectedSession;
    private string _message = "";
    private bool _isError;
    private string? _plateError;

    public MainViewModel()
    {
        StartCommand = new RelayCommand(StartParking, CanStart);
        EndCommand = new RelayCommand(EndParking, CanEnd);
        DeleteCommand = new RelayCommand(DeleteSession, () => SelectedSession != null);
        ExportCommand = new RelayCommand(ExportReport);

        LoadSessions();
    }

    // --- Listák ---

    // Példa óradíjak, nem valós tarifák
    public List<Zone> Zones { get; } =
    [
        new Zone("Budapest – Belváros", 600),
        new Zone("Budapest – Külső kerület", 300),
        new Zone("Eger – Centrum", 300),
        new Zone("Debrecen – Centrum", 350),
        new Zone("Szeged – Centrum", 320),
    ];

    // Az ObservableCollection szól a DataGridnek, ha elem kerül bele vagy törlődik
    public ObservableCollection<ParkingSession> Sessions { get; } = [];

    // --- Beviteli mezők (kétirányú kötés) ---

    public string PlateInput
    {
        get => _plateInput;
        set
        {
            if (SetProperty(ref _plateInput, value))
                ValidatePlateInput();
        }
    }

    public Zone? SelectedZone
    {
        get => _selectedZone;
        set => SetProperty(ref _selectedZone, value);
    }

    public string StartTimeInput
    {
        get => _startTimeInput;
        set => SetProperty(ref _startTimeInput, value);
    }

    public string EndTimeInput
    {
        get => _endTimeInput;
        set => SetProperty(ref _endTimeInput, value);
    }

    public ParkingSession? SelectedSession
    {
        get => _selectedSession;
        set => SetProperty(ref _selectedSession, value);
    }

    // --- Visszajelzés ---

    public string Message
    {
        get => _message;
        private set => SetProperty(ref _message, value);
    }

    public bool IsError
    {
        get => _isError;
        private set => SetProperty(ref _isError, value);
    }

    // --- Statisztika ---

    public int ActiveCount => Sessions.Count(s => s.IsActive);

    public int MonthlyTotal => ParkingLogic.MonthlyTotal(Sessions, DateTime.Now.Year, DateTime.Now.Month);

    // --- Parancsok ---

    public RelayCommand StartCommand { get; }
    public RelayCommand EndCommand { get; }
    public RelayCommand DeleteCommand { get; }
    public RelayCommand ExportCommand { get; }

    private bool CanStart() => !string.IsNullOrWhiteSpace(PlateInput) && SelectedZone != null;

    private bool CanEnd() => SelectedSession != null && SelectedSession.IsActive;

    private void StartParking()
    {
        string? error = ParkingLogic.ValidateStart(PlateInput, SelectedZone, StartTimeInput, Sessions,
            DateTime.Now, out DateTime start);
        if (error != null)
        {
            ShowError(error);
            return;
        }

        // Az ellenőrzés után a zóna biztosan nem null
        var session = new ParkingSession(ParkingLogic.NormalizePlate(PlateInput), SelectedZone!, start);
        Sessions.Add(session);
        SelectedSession = session;
        StartTimeInput = "";

        ShowInfo($"Parkolás elindítva: {session.Plate}, {session.Zone.Name}, {start:HH:mm}.");
        RefreshStats();
        SaveSessions();
    }

    private void EndParking()
    {
        string? error = ParkingLogic.ValidateEnd(SelectedSession, EndTimeInput, DateTime.Now, out DateTime end);
        if (error != null)
        {
            ShowError(error);
            return;
        }

        // Az End beállítása frissíti a DataGrid sort (PropertyChanged)
        ParkingSession session = SelectedSession!;
        session.End = end;
        EndTimeInput = "";

        ShowInfo($"Parkolás lezárva: {session.Plate}, {session.DurationText}, {session.Cost} Ft.");
        RefreshStats();
        SaveSessions();
    }

    private void DeleteSession()
    {
        ParkingSession? session = SelectedSession;
        if (session == null)
            return;

        Sessions.Remove(session);

        ShowInfo($"Parkolás törölve: {session.Plate}.");
        RefreshStats();
        SaveSessions();
    }

    private void ExportReport()
    {
        DateTime now = DateTime.Now;
        try
        {
            string path = ParkingLogic.SaveMonthlyReport(Sessions, now.Year, now.Month);
            ShowInfo($"Havi elszámolás mentve: {path}");
        }
        catch (IOException ex)
        {
            // Pl. ha a fájl nyitva van Excelben
            ShowError($"Nem sikerült menteni a fájlt: {ex.Message}");
        }
    }

    // --- Mentés / betöltés (JSON) ---

    private void LoadSessions()
    {
        try
        {
            foreach (ParkingSession session in SessionStorage.Load())
                Sessions.Add(session);
        }
        catch (Exception ex) when (ex is IOException or JsonException)
        {
            ShowError("Nem sikerült betölteni a mentett parkolásokat.");
        }
    }

    private void SaveSessions()
    {
        try
        {
            SessionStorage.Save(Sessions);
        }
        catch (IOException)
        {
            ShowError("Nem sikerült menteni a parkolásokat.");
        }
    }

    // --- Mezővalidáció (INotifyDataErrorInfo): piros keret + tooltip a rendszám mezőn ---

    public event EventHandler<DataErrorsChangedEventArgs>? ErrorsChanged;

    public bool HasErrors => _plateError != null;

    public IEnumerable GetErrors(string? propertyName)
    {
        if (propertyName == nameof(PlateInput) && _plateError != null)
            return new[] { _plateError };

        return Array.Empty<string>();
    }

    // Üres mező nem hiba (azt a CanExecute kezeli), csak a rossz formátum
    private void ValidatePlateInput()
    {
        string? error = string.IsNullOrWhiteSpace(PlateInput) || ParkingLogic.IsValidPlate(PlateInput)
            ? null
            : ParkingLogic.InvalidPlateMessage;

        if (error == _plateError)
            return;

        _plateError = error;
        ErrorsChanged?.Invoke(this, new DataErrorsChangedEventArgs(nameof(PlateInput)));
    }

    // --- Segédmetódusok ---

    private void ShowError(string text)
    {
        Message = text;
        IsError = true;
    }

    private void ShowInfo(string text)
    {
        Message = text;
        IsError = false;
    }

    // A számolt tulajdonságokról külön kell szólni a felületnek
    private void RefreshStats()
    {
        OnPropertyChanged(nameof(ActiveCount));
        OnPropertyChanged(nameof(MonthlyTotal));
    }
}
