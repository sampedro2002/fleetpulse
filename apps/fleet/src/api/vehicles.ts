import { apiGet } from "./httpClient";
import type { Vehicle } from "./types";

export function fetchVehicles(token: string): Promise<Vehicle[]> {
  return apiGet<Vehicle[]>("/v1/vehicles", token);
}
