// Model of GET /api/v1/vehicles, from packages/contracts/components.yaml
// (schemas Vehicle, GpsDevice and LiveState).

export type DeviceType = "COBAN" | "PHONE" | "OSMAND";

export interface GpsDevice {
  imei: string;
  type: DeviceType;
  ownership: "BOUGHT" | "RENTED" | "CUSTOMER";
  installationStatus?: "PENDING" | "INSTALLED";
}

export interface LiveState {
  online: boolean;
  lat: number;
  lon: number;
  /** km/h */
  speed?: number | null;
  heading?: number | null;
  /** ISO 8601 date-time */
  recordedAt: string;
}

export interface Vehicle {
  id: string;
  plate: string;
  model: string;
  driverId?: string | null;
  ownerId?: string | null;
  device: GpsDevice;
  /** Absent when the device never reported. */
  live?: LiveState | null;
}
