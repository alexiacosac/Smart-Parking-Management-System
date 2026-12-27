package com.smartparking.parking.state;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.smartparking.parking.domain.ParkingSpace;
import com.smartparking.parking.domain.SpaceStatus;
import com.smartparking.parking.domain.SpaceType;
import java.util.Map;
import java.util.function.Consumer;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ParkingSpaceStateTest {
    private static final Map<String, Consumer<ParkingSpace>> OPERATIONS = Map.of(
            "reserve", ParkingSpace::reserve,
            "occupy", ParkingSpace::occupy,
            "release", ParkingSpace::release,
            "markOutOfService", ParkingSpace::markOutOfService);

    /** The complete transition table; "-" means the operation is illegal. */
    @ParameterizedTest
    @CsvSource({
            "AVAILABLE,      reserve, RESERVED", "AVAILABLE,      occupy, OCCUPIED",
            "AVAILABLE,      release, -",        "AVAILABLE,      markOutOfService, OUT_OF_SERVICE",
            "RESERVED,       reserve, -",        "RESERVED,       occupy, OCCUPIED",
            "RESERVED,       release, AVAILABLE", "RESERVED,       markOutOfService, -",
            "OCCUPIED,       reserve, -",        "OCCUPIED,       occupy, -",
            "OCCUPIED,       release, AVAILABLE", "OCCUPIED,       markOutOfService, -",
            "OUT_OF_SERVICE, reserve, -",        "OUT_OF_SERVICE, occupy, -",
            "OUT_OF_SERVICE, release, AVAILABLE", "OUT_OF_SERVICE, markOutOfService, -"})
    void transitions(SpaceStatus from, String operation, String expected) {
        ParkingSpace space = new ParkingSpace("S1", "A1", SpaceType.STANDARD, null);
        space.changeState(ParkingSpaceState.of(from));
        if (expected.equals("-")) {
            assertThatThrownBy(() -> OPERATIONS.get(operation).accept(space))
                    .isInstanceOf(InvalidStateTransitionException.class)
                    .hasMessageStartingWith("Space A1 is " + from + " - cannot ");
            assertThat(space.getStatus()).isEqualTo(from);
        } else {
            OPERATIONS.get(operation).accept(space);
            assertThat(space.getStatus()).isEqualTo(SpaceStatus.valueOf(expected));
        }
    }
}
