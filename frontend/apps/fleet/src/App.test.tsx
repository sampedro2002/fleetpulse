import { afterEach, describe, expect, it, vi } from "vitest";
import { cleanup, fireEvent, render, screen } from "@testing-library/react";
import type { Session } from "./auth/useSession";
import { App } from "./App";

const session: Session = {
  status: "signedOut",
  userName: null,
  accessToken: null,
  error: null,
  signIn: vi.fn(),
  signOut: vi.fn(),
};
let current = session;

vi.mock("./auth/useSession", () => ({ useSession: () => current }));
vi.mock("./features/map/useLivePositions", () => ({ useLivePositions: () => false }));
vi.mock("./features/vehicles/useVehicleList", () => ({
  useVehicleList: () => ({ state: "empty", rows: [], retry: vi.fn() }),
}));

describe("App", () => {
  afterEach(cleanup);

  it("shows a loading message while the session loads", () => {
    current = { ...session, status: "loading" };
    render(<App />);
    expect(screen.getByRole("status").textContent).toBe("Loading…");
  });

  it("shows the login view with the error and signs in", () => {
    current = { ...session, status: "error", error: "network" };
    render(<App />);
    expect(screen.getByRole("alert").textContent).toBe("Sign in failed: network");
    fireEvent.click(screen.getByRole("button", { name: "Sign in" }));
    expect(session.signIn).toHaveBeenCalledOnce();
  });

  it("shows the user, the vehicles and logs out", () => {
    current = { ...session, status: "signedIn", userName: "Ana", accessToken: "t" };
    render(<App />);
    expect(screen.getByText("Ana")).toBeTruthy();
    expect(screen.getByRole("status").textContent).toBe("No vehicles yet.");
    fireEvent.click(screen.getByRole("button", { name: "Logout" }));
    expect(session.signOut).toHaveBeenCalledOnce();
  });
});
