package track;

import org.junit.jupiter.api.Test;
import track.model.Model;
import track.model.scenario.Scenario;
import track.model.scenario.ScenarioRegistry;

import static org.junit.jupiter.api.Assertions.*;

class ScenarioTest {

    private static final double DT = 0.05;

    private Model.State execute(Scenario scenario) {
        Model model = new Model();
        scenario.setup(model);

        while (model.state().time() < scenario.duration() - 1e-9) {
            double remaining = scenario.duration() - model.state().time();
            model.step(Math.min(DT, remaining));
        }

        return model.state();
    }

    @Test
    void accelerationScenario() {
        Scenario scenario = ScenarioRegistry.ACCELERATION;
        Model.State state = execute(scenario);

        assertEquals(25, state.x(), 1e-6);
        assertEquals(10, state.speed(), 1e-6);
        assertTrue(scenario.passed(state), scenario.report(state));
    }

    @Test
    void brakingScenario() {
        Scenario scenario = ScenarioRegistry.BRAKING;
        Model.State state = execute(scenario);

        assertEquals(12.5, state.x(), 1e-6);
        assertEquals(0, state.speed(), 1e-6);
        assertTrue(scenario.passed(state), scenario.report(state));
    }

    @Test
    void uniformScenario() {
        Scenario scenario = ScenarioRegistry.UNIFORM;
        Model.State state = execute(scenario);

        assertEquals(50, state.x(), 1e-6);
        assertEquals(5, state.speed(), 1e-6);
        assertTrue(scenario.passed(state), scenario.report(state));
    }

    @Test
    void automaticScenario() {
        Scenario scenario = ScenarioRegistry.AUTOMATIC;
        Model.State state = execute(scenario);

        assertTrue(scenario.passed(state), scenario.report(state));
    }

    @Test
    void violationScenario() {
        Scenario scenario = ScenarioRegistry.VIOLATION;
        Model.State state = execute(scenario);

        assertEquals(166, state.x(), 1e-6);
        assertEquals(1, state.violations());
        assertTrue(scenario.passed(state), scenario.report(state));
    }

    @Test
    void independentScenarios() {
        Model.State first = execute(ScenarioRegistry.ACCELERATION);
        execute(ScenarioRegistry.BRAKING);
        Model.State second = execute(ScenarioRegistry.ACCELERATION);

        assertEquals(first.x(), second.x(), 1e-9);
        assertEquals(first.speed(), second.speed(), 1e-9);
    }
}