package track;

import org.junit.jupiter.api.Test;
import track.model.Model;
import track.model.TrafficLight;

import static org.junit.jupiter.api.Assertions.*;
import static track.model.TrafficLight.Phase.*;

class TrafficLightTest {

    @Test
    void phases() {
        TrafficLight light = new TrafficLight(100, 5, 1, 5, 1, 2, true);

        assertEquals(RED, light.phase(0));
        assertEquals(RED_YELLOW, light.phase(5.5));
        assertEquals(GREEN, light.phase(7));
        assertEquals(FLASH_GREEN, light.phase(11.5));
        assertEquals(YELLOW, light.phase(12.5));
    }

    @Test
    void cycle() {
        TrafficLight light = new TrafficLight(100, 5, 1, 5, 1, 2, true);

        assertEquals(14, light.cycle(), 1e-9);
    }

    @Test
    void remainingTime() {
        TrafficLight light = TrafficLight.of(100, 15, 20);

        assertEquals(10, light.remaining(5), 1e-9);
    }

    @Test
    void disabledLight() {
        TrafficLight light = TrafficLight.of(100, 15, 20).withEnabled(false);

        assertEquals(OFF, light.phase(0));
        assertEquals(0, light.remaining(0), 1e-9);
    }

    @Test
    void addLight() {
        Model model = new Model();
        model.addLight(200, 15, 20);
        var lights = model.state().lights();

        assertEquals(4, lights.size());
        assertEquals(800, lights.getLast().position(), 1e-9);
    }

    @Test
    void invalidLight() {
        assertThrows(IllegalArgumentException.class, () -> TrafficLight.of(-100, 15, 20));
    }
}
