package com.fleetpulse.coreapi.adapters.config;

import com.fleetpulse.coreapi.application.port.out.LiveStatePort;
import com.fleetpulse.coreapi.application.port.out.VehicleCatalogPort;
import com.fleetpulse.coreapi.application.usecase.ListVisibleVehiclesUseCase;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class VehicleConfiguration {

    @Bean
    ListVisibleVehiclesUseCase listVisibleVehiclesUseCase(
            VehicleCatalogPort vehicleCatalog,
            LiveStatePort liveStatePort) {
        return new ListVisibleVehiclesUseCase(vehicleCatalog, liveStatePort, Clock.systemUTC());
    }
}
