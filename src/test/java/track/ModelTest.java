package track;

import org.junit.jupiter.api.Test;
import track.model.Model;

import static org.junit.jupiter.api.Assertions.*;

class ModelTest {

    @Test
    void acceleration() {
        Model model = new Model();
        model.setPedal(2);
        model.step(5);

        assertEquals(10, model.state().speed(), 1e-9);
        assertEquals(25, model.state().x(), 1e-9);
    }

    @Test
    void braking() {
        Model model = new Model();
        model.setV(10);
        model.setPedal(-4);
        model.step(5);

        assertEquals(0, model.state().speed(), 1e-9);
        assertEquals(12.5, model.state().x(), 1e-9);
    }

    @Test
    void distanceToLight() {
        Model model = new Model();

        assertEquals(150, model.state().distance(), 1e-9);
        model.setX(100);

        assertEquals(50, model.state().distance(), 1e-9);
    }

    @Test
    void reset() {
        Model model = new Model();
        model.setPedal(2);
        model.step(5);
        model.reset();

        assertEquals(0, model.state().time(), 1e-9);
        assertEquals(0, model.state().x(), 1e-9);
        assertEquals(0, model.state().speed(), 1e-9);
        assertEquals(0, model.state().violations());
        assertFalse(model.state().running());
    }

    @Test
    void redLightViolation() {
        Model model = new Model();
        model.setX(149);
        model.setV(10);

        var events = model.step(0.2);

        assertEquals(1, model.state().violations());
        assertTrue(events.stream().anyMatch(e -> e.type().equals("Нарушение")));
    }

    @Test
    void automaticMovement() {
        Model model = new Model();

        model.setAutomatic(true);
        for (int i = 0; i < 200; i++)
            model.step(0.05);

        assertTrue(model.state().x() > 0);
        assertTrue(model.state().x() < 150);
        assertEquals(0, model.state().violations());
    }

    @Test
    void invalidTimeStep() {
        Model model = new Model();

        assertThrows(IllegalArgumentException.class, () -> model.step(-1));
    }
}
