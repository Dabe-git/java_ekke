using System.IO;
using System.Text.Json;
using ParkingApp.Models;

namespace ParkingApp.Services;

// Parkolások mentése és betöltése JSON fájlba (%AppData%\ParkingApp\sessions.json)
public static class SessionStorage
{
    public static readonly string FilePath = Path.Combine(
        Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData), "ParkingApp", "sessions.json");

    private static readonly JsonSerializerOptions Options = new() { WriteIndented = true };

    public static List<ParkingSession> Load()
    {
        if (!File.Exists(FilePath))
            return [];

        string json = File.ReadAllText(FilePath);
        return JsonSerializer.Deserialize<List<ParkingSession>>(json, Options) ?? [];
    }

    public static void Save(IEnumerable<ParkingSession> sessions)
    {
        Directory.CreateDirectory(Path.GetDirectoryName(FilePath)!);
        File.WriteAllText(FilePath, JsonSerializer.Serialize(sessions, Options));
    }
}
