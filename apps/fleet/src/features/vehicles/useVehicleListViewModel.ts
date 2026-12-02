import { useCallback, useEffect, useMemo } from "react";
import { useQuery } from "@tanstack/react-query";
import { ApiError } from "../../api/httpClient";
import { fetchVehicles } from "../../api/vehicles";
import type { Vehicle } from "../../api/types";
import { useSessionViewModel } from "../../auth/useSessionViewModel";

export type VehicleListState = "loading" | "error" | "empty" | "ready";
export type OnlineState = "Online" | "Offline" | "No data";

export interface VehicleRow {
  plate: string;
  model: string;
  deviceType: string;
  online: OnlineState;
  /** km/h; null when unknown. */
  speed: number | null;
  lastPositionAt: string;
}

export interface VehicleListViewModel {
  state: VehicleListState;
  rows: VehicleRow[];
  retry: () => void;
}

const LAST_POSITION_FORMAT = new Intl.DateTimeFormat(undefined, {
  dateStyle: "short",
  timeStyle: "short",
});

export const NEVER_REPORTED = "Never reported";

function formatLastPositionAt(recordedAt: string | undefined | null): string {
  if (!recordedAt) return NEVER_REPORTED;
  const date = new Date(recordedAt);
  if (Number.isNaN(date.getTime())) return NEVER_REPORTED;
  return LAST_POSITION_FORMAT.format(date);
}

/** Pure mapping from a vehicle to a table row. */
export function toRow(vehicle: Vehicle): VehicleRow {
  const live = vehicle.live ?? null;
  return {
    plate: vehicle.plate,
    model: vehicle.model,
    deviceType: vehicle.device.type,
    online: live ? (live.online ? "Online" : "Offline") : "No data",
    speed: live?.speed ?? null,
    lastPositionAt: live ? formatLastPositionAt(live.recordedAt) : NEVER_REPORTED,
  };
}

function isUnauthorized(error: unknown): boolean {
  return error instanceof ApiError && error.status === 401;
}

export function useVehicleListViewModel(): VehicleListViewModel {
  const session = useSessionViewModel();
  const isAuthenticated = session.status === "authenticated";
  const accessToken = session.accessToken;
  const signIn = session.signIn;

  const query = useQuery<Vehicle[], Error>({
    queryKey: ["vehicles"],
    queryFn: () => fetchVehicles(accessToken ?? ""),
    enabled: isAuthenticated,
    // No retry on 401; other failures use the default retry policy.
    retry: (failureCount, error) => !isUnauthorized(error) && failureCount < 3,
  });

  // A 401 means the session is no longer valid: trigger a fresh sign-in.
  const { error } = query;
  useEffect(() => {
    if (isUnauthorized(error)) {
      void signIn();
    }
  }, [error, signIn]);

  const rows = useMemo(() => (query.data ?? []).map(toRow), [query.data]);

  let state: VehicleListState;
  if (query.isPending || !isAuthenticated) {
    state = "loading";
  } else if (query.isError) {
    state = "error";
  } else if (rows.length === 0) {
    state = "empty";
  } else {
    state = "ready";
  }

  const refetch = query.refetch;
  const retry = useCallback(() => {
    void refetch();
  }, [refetch]);

  return { state, rows, retry };
}
