import { afterEach, describe, expect, it, vi } from "vitest";
import { cleanup, fireEvent, render, screen } from "@testing-library/react";
import { VehicleListView } from "./VehicleListView";
import type { VehicleRow } from "./useVehicleListViewModel";

afterEach(cleanup);

const rows: VehicleRow[] = [
  {
    plate: "DEMO-001",
    model: "Toyota Hilux",
    deviceType: "COBAN",
    online: "Online",
    speed: 42.5,
    lastPositionAt: "12/2/2026, 10:15 AM",
  },
];

function renderView(props: Partial<Parameters<typeof VehicleListView>[0]> = {}) {
  return render(<VehicleListView state="ready" rows={rows} retry={() => undefined} {...props} />);
}

describe("VehicleListView", () => {
  it("renders the loading state", () => {
    renderView({ state: "loading" });

    expect(screen.getByRole("status").textContent).toMatch(/loading/i);
    expect(screen.queryByRole("table")).toBeNull();
  });

  it("renders the empty state", () => {
    renderView({ state: "empty", rows: [] });

    expect(screen.getByRole("status").textContent).toMatch(/no vehicles/i);
    expect(screen.queryByRole("table")).toBeNull();
  });

  it("renders the error state with a retry button", () => {
    const retry = vi.fn();
    renderView({ state: "error", rows: [], retry });

    expect(screen.getByRole("alert")).toBeTruthy();
    const retryButton = screen.getByRole("button", { name: /retry/i });
    fireEvent.click(retryButton);
    expect(retry).toHaveBeenCalledTimes(1);
  });

  it("renders the ready state as an accessible table", () => {
    renderView({ state: "ready" });

    const table = screen.getByRole("table");
    expect(table).toBeTruthy();
    for (const header of ["Plate", "Model", "Device type", "Online", "Speed (km/h)", "Last position"]) {
      expect(screen.getByRole("columnheader", { name: header })).toBeTruthy();
    }
    expect(screen.getByRole("cell", { name: "DEMO-001" })).toBeTruthy();
    expect(screen.getByRole("cell", { name: "Toyota Hilux" })).toBeTruthy();
    expect(screen.getByRole("cell", { name: "COBAN" })).toBeTruthy();
    expect(screen.getByRole("cell", { name: "Online" })).toBeTruthy();
    expect(screen.getByRole("cell", { name: "42.5" })).toBeTruthy();
  });
});
