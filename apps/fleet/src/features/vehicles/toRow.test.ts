import { describe, expect, it } from "vitest";
import type { Vehicle } from "../../api/types";
import { NEVER_REPORTED, toRow } from "./useVehicleListViewModel";

const DATE_FORMAT = new Intl.DateTimeFormat(undefined, { dateStyle: "short", timeStyle: "short" });

function vehicle(overrides: Partial<Vehicle> = {}): Vehicle {
  return {
    id: "11111111-1111-1111-1111-111111111111",
    plate: "DEMO-001",
    model: "Toyota Hilux",
    device: { imei: "868120200000001", type: "COBAN", ownership: "BOUGHT" },
    ...overrides,
  };
}

describe("toRow", () => {
  it("maps a vehicle with live state", () => {
    const recordedAt = "2026-12-02T10:15:00.000Z";
    const row = toRow(
      vehicle({
        live: { lat: 4.6, lon: -74.08, speed: 42.5, heading: 90, recordedAt, online: true },
      }),
    );

    expect(row).toEqual({
      plate: "DEMO-001",
      model: "Toyota Hilux",
      deviceType: "COBAN",
      online: "Online",
      speed: 42.5,
      lastPositionAt: DATE_FORMAT.format(new Date(recordedAt)),
    });
  });

  it("maps an offline vehicle", () => {
    const recordedAt = "2026-12-01T08:00:00.000Z";
    const row = toRow(vehicle({ live: { lat: 4.6, lon: -74.08, recordedAt, online: false } }));

    expect(row.online).toBe("Offline");
    expect(row.speed).toBeNull();
    expect(row.lastPositionAt).toBe(DATE_FORMAT.format(new Date(recordedAt)));
  });

  it("maps a vehicle without live state", () => {
    const row = toRow(vehicle());

    expect(row).toEqual({
      plate: "DEMO-001",
      model: "Toyota Hilux",
      deviceType: "COBAN",
      online: "No data",
      speed: null,
      lastPositionAt: NEVER_REPORTED,
    });
    expect(NEVER_REPORTED).toBe("Never reported");
  });

  it("treats a null live as no data", () => {
    const row = toRow(vehicle({ live: null }));

    expect(row.online).toBe("No data");
    expect(row.lastPositionAt).toBe(NEVER_REPORTED);
  });
});
