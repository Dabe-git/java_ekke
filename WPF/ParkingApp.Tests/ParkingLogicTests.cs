using ParkingApp.Models;
using ParkingApp.Services;

namespace ParkingApp.Tests;

[TestClass]
public class ParkingLogicTests
{
    private static readonly Zone Belvaros = new("Budapest – Belváros", 600);
    private static readonly Zone Eger = new("Eger – Centrum", 300);

    // Rögzített "most", így a tesztek minden futtatáskor ugyanazt adják
    private static readonly DateTime Now = new(2026, 12, 10, 12, 0, 0);

    private static ParkingSession Closed(string plate, Zone zone, DateTime start, DateTime end) =>
        new(plate, zone, start) { End = end };

    // --- Rendszám ---

    [TestMethod]
    public void NormalizePlate_TrimsAndUppercases()
    {
        Assert.AreEqual("ABC-123", ParkingLogic.NormalizePlate("  abc-123 "));
        Assert.AreEqual("", ParkingLogic.NormalizePlate(null));
    }

    [TestMethod]
    [DataRow("ABC-123")]
    [DataRow("AA-BC-123")]
    [DataRow(" abc-123 ")]
    [DataRow("aa-bc-123")]
    public void IsValidPlate_AcceptsOldAndNewFormat(string plate)
    {
        Assert.IsTrue(ParkingLogic.IsValidPlate(plate));
    }

    [TestMethod]
    [DataRow("ABC123")]
    [DataRow("AB-123")]
    [DataRow("ABCD-123")]
    [DataRow("ABC-12")]
    [DataRow("AA-BC-12")]
    [DataRow("123-ABC")]
    [DataRow("")]
    [DataRow(null)]
    public void IsValidPlate_RejectsWrongFormat(string? plate)
    {
        Assert.IsFalse(ParkingLogic.IsValidPlate(plate));
    }

    // --- Idő ---

    [TestMethod]
    [DataRow("8:05", 8, 5)]
    [DataRow("08:05", 8, 5)]
    [DataRow(" 23:59 ", 23, 59)]
    [DataRow("0:00", 0, 0)]
    public void TryParseTime_ValidInput_ReturnsTimeOnGivenDay(string text, int hour, int minute)
    {
        bool ok = ParkingLogic.TryParseTime(text, Now, out DateTime result);

        Assert.IsTrue(ok);
        Assert.AreEqual(new DateTime(2026, 12, 10, hour, minute, 0), result);
    }

    [TestMethod]
    [DataRow("24:00")]
    [DataRow("12:60")]
    [DataRow("1205")]
    [DataRow("abc")]
    [DataRow("")]
    [DataRow(null)]
    public void TryParseTime_InvalidInput_ReturnsFalse(string? text)
    {
        Assert.IsFalse(ParkingLogic.TryParseTime(text, Now, out _));
    }

    // --- Költség: minden megkezdett 15 perc egy teljes blokk ---

    [TestMethod]
    [DataRow(80, 600, 900)]  // README példa: 6 blokk
    [DataRow(1, 600, 150)]   // 1 perc is egy teljes blokk
    [DataRow(15, 600, 150)]  // pontosan 1 blokk
    [DataRow(16, 600, 300)]  // 16 perc már 2 blokk
    [DataRow(60, 300, 300)]  // pontosan 1 óra
    [DataRow(45, 350, 263)]  // 262,5 Ft -> felfelé kerekítve
    public void CalculateCost_CountsStartedBlocks(int minutes, int hourlyRate, int expected)
    {
        DateTime start = new(2026, 12, 10, 8, 0, 0);

        int cost = ParkingLogic.CalculateCost(start, start.AddMinutes(minutes), hourlyRate);

        Assert.AreEqual(expected, cost);
    }

    [TestMethod]
    public void CalculateCost_EndNotAfterStart_IsZero()
    {
        DateTime start = new(2026, 12, 10, 8, 0, 0);

        Assert.AreEqual(0, ParkingLogic.CalculateCost(start, start, 600));
        Assert.AreEqual(0, ParkingLogic.CalculateCost(start, start.AddMinutes(-10), 600));
    }

    [TestMethod]
    public void Cost_ActiveSession_IsZero_ClosedSession_IsCalculated()
    {
        var session = new ParkingSession("ABC-123", Belvaros, new DateTime(2026, 12, 10, 8, 0, 0));
        Assert.AreEqual(0, session.Cost);

        session.End = new DateTime(2026, 12, 10, 9, 20, 0);
        Assert.AreEqual(900, session.Cost);
        Assert.AreEqual("1 ó 20 p", session.DurationText);
    }

    // --- Parkolás indításának ellenőrzése ---

    [TestMethod]
    public void ValidateStart_ValidInput_EmptyTime_StartsNow()
    {
        string? error = ParkingLogic.ValidateStart("abc-123", Belvaros, "", [], Now, out DateTime start);

        Assert.IsNull(error);
        Assert.AreEqual(Now, start);
    }

    [TestMethod]
    public void ValidateStart_ValidInput_WithTime_UsesGivenTime()
    {
        string? error = ParkingLogic.ValidateStart("ABC-123", Belvaros, "08:30", [], Now, out DateTime start);

        Assert.IsNull(error);
        Assert.AreEqual(new DateTime(2026, 12, 10, 8, 30, 0), start);
    }

    [TestMethod]
    public void ValidateStart_InvalidPlate_ReturnsError()
    {
        string? error = ParkingLogic.ValidateStart("ABC123", Belvaros, "", [], Now, out _);

        Assert.AreEqual(ParkingLogic.InvalidPlateMessage, error);
    }

    [TestMethod]
    public void ValidateStart_NoZone_ReturnsError()
    {
        string? error = ParkingLogic.ValidateStart("ABC-123", null, "", [], Now, out _);

        Assert.AreEqual("Válassz zónát!", error);
    }

    [TestMethod]
    public void ValidateStart_PlateAlreadyActive_ReturnsError()
    {
        var active = new ParkingSession("ABC-123", Belvaros, Now.AddHours(-1));

        // Kisbetűvel beírva is ugyanaz az autó
        string? error = ParkingLogic.ValidateStart("abc-123", Eger, "", [active], Now, out _);

        Assert.AreEqual("A(z) ABC-123 autónak már van aktív parkolása.", error);
    }

    [TestMethod]
    public void ValidateStart_PlateWithClosedSession_IsAllowed()
    {
        var closed = Closed("ABC-123", Belvaros, Now.AddHours(-3), Now.AddHours(-2));

        string? error = ParkingLogic.ValidateStart("ABC-123", Belvaros, "", [closed], Now, out _);

        Assert.IsNull(error);
    }

    [TestMethod]
    public void ValidateStart_WrongTimeFormat_ReturnsError()
    {
        string? error = ParkingLogic.ValidateStart("ABC-123", Belvaros, "8.30", [], Now, out _);

        Assert.AreEqual("Hibás kezdési idő. Formátum: ÓÓ:PP.", error);
    }

    [TestMethod]
    public void ValidateStart_FutureTime_ReturnsError()
    {
        string? error = ParkingLogic.ValidateStart("ABC-123", Belvaros, "12:01", [], Now, out _);

        Assert.AreEqual("A kezdési idő nem lehet a jövőben.", error);
    }

    // --- Parkolás lezárásának ellenőrzése ---

    [TestMethod]
    public void ValidateEnd_ActiveSession_EmptyTime_EndsNow()
    {
        var session = new ParkingSession("ABC-123", Belvaros, Now.AddHours(-1));

        string? error = ParkingLogic.ValidateEnd(session, "", Now, out DateTime end);

        Assert.IsNull(error);
        Assert.AreEqual(Now, end);
    }

    [TestMethod]
    public void ValidateEnd_NoSelection_ReturnsError()
    {
        string? error = ParkingLogic.ValidateEnd(null, "", Now, out _);

        Assert.AreEqual("Válassz ki egy aktív parkolást!", error);
    }

    [TestMethod]
    public void ValidateEnd_AlreadyClosed_ReturnsError()
    {
        var session = Closed("ABC-123", Belvaros, Now.AddHours(-2), Now.AddHours(-1));

        string? error = ParkingLogic.ValidateEnd(session, "", Now, out _);

        Assert.AreEqual("Válassz ki egy aktív parkolást!", error);
    }

    [TestMethod]
    public void ValidateEnd_WrongTimeFormat_ReturnsError()
    {
        var session = new ParkingSession("ABC-123", Belvaros, Now.AddHours(-1));

        string? error = ParkingLogic.ValidateEnd(session, "xx", Now, out _);

        Assert.AreEqual("Hibás befejezési idő. Formátum: ÓÓ:PP.", error);
    }

    [TestMethod]
    [DataRow("10:00")] // a kezdés előtt
    [DataRow("11:00")] // pontosan a kezdéskor
    public void ValidateEnd_NotAfterStart_ReturnsError(string endTime)
    {
        var session = new ParkingSession("ABC-123", Belvaros, new DateTime(2026, 12, 10, 11, 0, 0));

        string? error = ParkingLogic.ValidateEnd(session, endTime, Now, out _);

        Assert.AreEqual("A befejezés nem lehet a kezdés előtt.", error);
    }

    // --- Havi összesítés ---

    [TestMethod]
    public void MonthlyTotal_CountsOnlyClosedSessionsStartedInMonth()
    {
        List<ParkingSession> sessions =
        [
            Closed("ABC-123", Belvaros, new(2026, 12, 1, 8, 0, 0), new(2026, 12, 1, 9, 20, 0)),   // 900
            Closed("AA-BC-123", Eger, new(2026, 12, 5, 10, 0, 0), new(2026, 12, 5, 11, 0, 0)),    // 300
            Closed("XYZ-999", Belvaros, new(2026, 11, 30, 8, 0, 0), new(2026, 11, 30, 9, 0, 0)),  // november
            new ParkingSession("DEF-456", Belvaros, new(2026, 12, 10, 8, 0, 0)),                  // még aktív
        ];

        Assert.AreEqual(1200, ParkingLogic.MonthlyTotal(sessions, 2026, 12));
        Assert.AreEqual(600, ParkingLogic.MonthlyTotal(sessions, 2026, 11));
        Assert.AreEqual(0, ParkingLogic.MonthlyTotal(sessions, 2026, 10));
    }

    [TestMethod]
    public void MonthlyTotal_SessionBelongsToStartMonth()
    {
        // Hónap utolsó éjszakáján kezdődik, a következő hónapban ér véget
        List<ParkingSession> sessions =
        [
            Closed("ABC-123", Eger, new(2026, 11, 30, 23, 30, 0), new(2026, 12, 1, 0, 30, 0)),
        ];

        Assert.AreEqual(300, ParkingLogic.MonthlyTotal(sessions, 2026, 11));
        Assert.AreEqual(0, ParkingLogic.MonthlyTotal(sessions, 2026, 12));
    }

    // --- CSV riport ---

    [TestMethod]
    public void BuildCsv_ContainsHeaderRowsInOrderAndTotal()
    {
        List<ParkingSession> sessions =
        [
            Closed("AA-BC-123", Eger, new(2026, 12, 5, 10, 0, 0), new(2026, 12, 5, 11, 0, 0)),
            Closed("ABC-123", Belvaros, new(2026, 12, 1, 8, 0, 0), new(2026, 12, 1, 9, 20, 0)),
            new ParkingSession("DEF-456", Belvaros, new(2026, 12, 10, 8, 0, 0)),
        ];

        string csv = ParkingLogic.BuildCsv(sessions, 2026, 12);

        string expected = string.Join(Environment.NewLine,
            "Rendszám;Zóna;Kezdés;Befejezés;Időtartam;Költség (Ft)",
            "ABC-123;Budapest – Belváros;2026-12-01 08:00;2026-12-01 09:20;1 ó 20 p;900",
            "AA-BC-123;Eger – Centrum;2026-12-05 10:00;2026-12-05 11:00;1 ó 0 p;300",
            "Összesen;;;;;1200") + Environment.NewLine;
        Assert.AreEqual(expected, csv);
    }

    [TestMethod]
    public void BuildCsv_EmptyMonth_HasHeaderAndZeroTotal()
    {
        string csv = ParkingLogic.BuildCsv([], 2026, 12);

        string expected = "Rendszám;Zóna;Kezdés;Befejezés;Időtartam;Költség (Ft)" + Environment.NewLine
                        + "Összesen;;;;;0" + Environment.NewLine;
        Assert.AreEqual(expected, csv);
    }
}
