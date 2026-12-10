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

    public static List<ParkingSession> Load() => Load(FilePath);

    public static void Save(IEnumerable<ParkingSession> sessions) => Save(sessions, FilePath);

    // Útvonallal: a tesztek ideiglenes fájlt használnak, nem a valódi adatokat
    public static List<ParkingSession> Load(string path)
    {
        if (!File.Exists(path))
            return [];

        string json = File.ReadAllText(path);
        return JsonSerializer.Deserialize<List<ParkingSession>>(json, Options) ?? [];
    }

    public static void Save(IEnumerable<ParkingSession> sessions, string path)
    {
        Directory.CreateDirectory(Path.GetDirectoryName(path)!);
        File.WriteAllText(path, JsonSerializer.Serialize(sessions, Options));
    }
}
