namespace ParkingApp.Models;

// Parkolási zóna óradíjjal
public class Zone
{
    public string Name { get; }
    public int HourlyRate { get; } // Ft/óra

    public Zone(string name, int hourlyRate)
    {
        Name = name;
        HourlyRate = hourlyRate;
    }

    // Ez jelenik meg a ComboBoxban
    public override string ToString() => $"{Name} ({HourlyRate} Ft/óra)";
}
