import { useVehicleListViewModel } from "./useVehicleListViewModel";
import { VehicleListView } from "./VehicleListView";

// Connects the view model to the pure view.
export function VehicleListScreen() {
  const { state, rows, retry } = useVehicleListViewModel();
  return <VehicleListView state={state} rows={rows} retry={retry} />;
}
