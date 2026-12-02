// API types matching packages/contracts/openapi.yaml (Vehicle, GpsDevice, LiveState).

export type DeviceType = "COBAN" | "PHONE" | "OSMAND";
export type DeviceOwnership = "BOUGHT" | "RENTED" | "CUSTOMER";
export type InstallationStatus = "PENDING" | "INSTALLED";

export interface Device {
  imei: string;
  type: DeviceType;
  ownership: DeviceOwnership;
  installationStatus?: InstallationStatus;
}

export interface LiveState {
  lat: number;
  lon: number;
  /** km/h */
  speed?: number | null;
  heading?: number | null;
  recordedAt: string;
  online: boolean;
}

export interface Vehicle {
  id: string;
  plate: string;
  model: string;
  driverId?: string | null;
  ownerId?: string | null;
  device: Device;
  /** Absent when the device never reported. */
  live?: LiveState | null;
}
