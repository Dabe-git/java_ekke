using System.IO;
using ParkingApp.Models;
using ParkingApp.Services;

namespace ParkingApp.Tests;

// JSON mentés és betöltés ideiglenes fájllal (a valódi %AppData% adatokhoz nem nyúl)
[TestClass]
public class SessionStorageTests
{
    private string _path = "";

    [TestInitialize]
    public void Setup()
    {
        _path = Path.Combine(Path.GetTempPath(), "ParkingAppTests", Guid.NewGuid() + ".json");
    }

    [TestCleanup]
    public void Cleanup()
    {
        if (File.Exists(_path))
            File.Delete(_path);
    }

    [TestMethod]
    public void SaveThenLoad_KeepsAllData()
    {
        var zone = new Zone("Eger – Centrum", 300);
        List<ParkingSession> sessions =
        [
            new ParkingSession("ABC-123", zone, new DateTime(2026, 12, 10, 8, 0, 0)) { End = new DateTime(2026, 12, 10, 9, 20, 0) },
            new ParkingSession("AA-BC-123", zone, new DateTime(2026, 12, 10, 10, 15, 0)),
        ];

        SessionStorage.Save(sessions, _path);
        List<ParkingSession> loaded = SessionStorage.Load(_path);

        Assert.HasCount(2, loaded);

        Assert.AreEqual("ABC-123", loaded[0].Plate);
        Assert.AreEqual("Eger – Centrum", loaded[0].Zone.Name);
        Assert.AreEqual(300, loaded[0].Zone.HourlyRate);
        Assert.AreEqual(new DateTime(2026, 12, 10, 8, 0, 0), loaded[0].Start);
        Assert.AreEqual(new DateTime(2026, 12, 10, 9, 20, 0), loaded[0].End);
        Assert.AreEqual(450, loaded[0].Cost);

        Assert.AreEqual("AA-BC-123", loaded[1].Plate);
        Assert.IsTrue(loaded[1].IsActive);
    }

    [TestMethod]
    public void Save_DoesNotWriteCalculatedProperties()
    {
        var session = new ParkingSession("ABC-123", new Zone("Eger – Centrum", 300), new DateTime(2026, 12, 10, 8, 0, 0));

        SessionStorage.Save([session], _path);
        string json = File.ReadAllText(_path);

        Assert.Contains("\"Plate\"", json);
        Assert.DoesNotContain("\"Cost\"", json);
        Assert.DoesNotContain("\"Status\"", json);
        Assert.DoesNotContain("\"IsActive\"", json);
        Assert.DoesNotContain("\"DurationText\"", json);
    }

    [TestMethod]
    public void Load_MissingFile_ReturnsEmptyList()
    {
        List<ParkingSession> loaded = SessionStorage.Load(_path);

        Assert.IsEmpty(loaded);
    }
}
