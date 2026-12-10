package hu.parking.model;

// Utcai parkolási zóna díjszabása
public record Zone(String name, int hourlyRate, int maxMinutes) {
}
