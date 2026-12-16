package track.model.scenario;

public final class ScenarioRegistry {

    private ScenarioRegistry() {}

    public static final Scenario ACCELERATION = new AccelerationScenario();
    public static final Scenario BRAKING = new BrakingScenario();
    public static final Scenario UNIFORM = new UniformScenario();
    public static final Scenario AUTOMATIC = new AutomaticScenario();
    public static final Scenario VIOLATION = new ViolationScenario();

    public static Scenario[] values() {
        return new Scenario[]{
                ACCELERATION,
                BRAKING,
                UNIFORM,
                AUTOMATIC,
                VIOLATION
        };
    }
}