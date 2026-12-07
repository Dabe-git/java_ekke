using System.Globalization;
using System.IO;
using System.Text;
using System.Text.RegularExpressions;
using ParkingApp.Models;

namespace ParkingApp.Services;

// Üzleti szabályok: ellenőrzés, számítás, riport (WPF nélkül, tesztelhető)
public static class ParkingLogic
{
    public const int BlockMinutes = 15;
    public const string InvalidPlateMessage = "Hibás rendszám. Formátum: ABC-123 vagy AA-BC-123.";

    private static readonly Regex PlateRegex = new(@"^([A-Z]{3}-\d{3}|[A-Z]{2}-[A-Z]{2}-\d{3})$");

    // --- Rendszám ---

    public static string NormalizePlate(string? plate) => (plate ?? "").Trim().ToUpperInvariant();

    public static bool IsValidPlate(string? plate) => PlateRegex.IsMatch(NormalizePlate(plate));

    public static bool HasActiveSession(IEnumerable<ParkingSession> sessions, string plate) =>
        sessions.Any(s => s.IsActive && s.Plate == plate);

    // --- Idő ---

    // "ÓÓ:PP" -> a megadott nap ennyi órakor
    public static bool TryParseTime(string? text, DateTime day, out DateTime result)
    {
        result = default;
        if (!TimeOnly.TryParseExact(text?.Trim(), ["H:mm", "HH:mm"], CultureInfo.InvariantCulture,
                DateTimeStyles.None, out TimeOnly time))
            return false;

        result = day.Date + time.ToTimeSpan();
        return true;
    }

    // --- Költség ---

    // Minden megkezdett 15 perc egy teljes blokk
    public static int CalculateCost(DateTime start, DateTime end, int hourlyRate)
    {
        if (end <= start)
            return 0;

        double minutes = (end - start).TotalMinutes;
        double blocks = Math.Ceiling(minutes / BlockMinutes);
        return (int)Math.Round(blocks * BlockMinutes * hourlyRate / 60, MidpointRounding.AwayFromZero);
    }

    // --- Ellenőrzés (null = nincs hiba) ---

    public static string? ValidateStart(string? plateInput, Zone? zone, string? startTimeInput,
        IEnumerable<ParkingSession> sessions, DateTime now, out DateTime start)
    {
        start = now;
        string plate = NormalizePlate(plateInput);

        if (!IsValidPlate(plate))
            return InvalidPlateMessage;
        if (zone == null)
            return "Válassz zónát!";
        if (HasActiveSession(sessions, plate))
            return $"A(z) {plate} autónak már van aktív parkolása.";

        // Üres mező = most
        if (!string.IsNullOrWhiteSpace(startTimeInput))
        {
            if (!TryParseTime(startTimeInput, now, out start))
                return "Hibás kezdési idő. Formátum: ÓÓ:PP.";
            if (start > now)
                return "A kezdési idő nem lehet a jövőben.";
        }

        return null;
    }

    public static string? ValidateEnd(ParkingSession? session, string? endTimeInput, DateTime now, out DateTime end)
    {
        end = now;

        if (session == null || !session.IsActive)
            return "Válassz ki egy aktív parkolást!";

        if (!string.IsNullOrWhiteSpace(endTimeInput) && !TryParseTime(endTimeInput, now, out end))
            return "Hibás befejezési idő. Formátum: ÓÓ:PP.";
        if (end <= session.Start)
            return "A befejezés nem lehet a kezdés előtt.";

        return null;
    }

    // --- Havi összesítés ---

    public static IEnumerable<ParkingSession> ClosedSessionsInMonth(IEnumerable<ParkingSession> sessions, int year, int month) =>
        sessions.Where(s => !s.IsActive && s.Start.Year == year && s.Start.Month == month)
                .OrderBy(s => s.Start);

    public static int MonthlyTotal(IEnumerable<ParkingSession> sessions, int year, int month) =>
        ClosedSessionsInMonth(sessions, year, month).Sum(s => s.Cost);

    // --- CSV riport ---

    public static string BuildCsv(IEnumerable<ParkingSession> sessions, int year, int month)
    {
        const string dateFormat = "yyyy-MM-dd HH:mm";
        List<ParkingSession> monthSessions = ClosedSessionsInMonth(sessions, year, month).ToList();

        var sb = new StringBuilder();
        sb.AppendLine("Rendszám;Zóna;Kezdés;Befejezés;Időtartam;Költség (Ft)");

        foreach (ParkingSession s in monthSessions)
        {
            string start = s.Start.ToString(dateFormat, CultureInfo.InvariantCulture);
            string end = s.End?.ToString(dateFormat, CultureInfo.InvariantCulture) ?? "";
            sb.AppendLine(string.Join(";", s.Plate, s.Zone.Name, start, end, s.DurationText, s.Cost));
        }

        sb.AppendLine("Összesen;;;;;" + monthSessions.Sum(s => s.Cost));
        return sb.ToString();
    }

    // Dokumentumok mappába ment, UTF-8 BOM-mal (Excel így jól mutatja az ékezeteket)
    public static string SaveMonthlyReport(IEnumerable<ParkingSession> sessions, int year, int month)
    {
        string folder = Environment.GetFolderPath(Environment.SpecialFolder.MyDocuments);
        string path = Path.Combine(folder, $"parkolas_{year}-{month:00}.csv");
        File.WriteAllText(path, BuildCsv(sessions, year, month), new UTF8Encoding(true));
        return path;
    }
}
