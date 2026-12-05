import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { App } from "./App";

describe("App", () => {
  it("renders customer heading and primary action", () => {
    render(<App />);

    expect(screen.getByRole("heading", { name: "FleetPulse Customer" })).toBeTruthy();
    expect(screen.getByRole("button", { name: "Track Shipment" })).toBeTruthy();
  });
});
