using System.Text.Json.Serialization;
using ParkingApp.Core;
using ParkingApp.Services;

namespace ParkingApp.Models;

// Egy parkolás: rendszám, zóna, kezdés, befejezés (null = még aktív)
public class ParkingSession : ObservableObject
{
    private DateTime? _end;

    public string Plate { get; }
    public Zone Zone { get; }
    public DateTime Start { get; }

    public DateTime? End
    {
        get => _end;
        set
        {
            if (SetProperty(ref _end, value))
            {
                // A számolt tulajdonságok is változnak, a DataGrid sor frissüljön
                OnPropertyChanged(nameof(IsActive));
                OnPropertyChanged(nameof(Status));
                OnPropertyChanged(nameof(DurationText));
                OnPropertyChanged(nameof(Cost));
            }
        }
    }

    public ParkingSession(string plate, Zone zone, DateTime start)
    {
        Plate = plate;
        Zone = zone;
        Start = start;
    }

    // A számolt tulajdonságokat nem mentjük JSON-be
    [JsonIgnore]
    public bool IsActive => End == null;

    [JsonIgnore]
    public string Status => IsActive ? "Aktív" : "Lezárt";

    [JsonIgnore]
    public string DurationText
    {
        get
        {
            if (End == null)
                return "–";

            TimeSpan duration = End.Value - Start;
            return $"{(int)duration.TotalHours} ó {duration.Minutes} p";
        }
    }

    // Aktív parkolásnál még 0
    [JsonIgnore]
    public int Cost => End == null ? 0 : ParkingLogic.CalculateCost(Start, End.Value, Zone.HourlyRate);
}
