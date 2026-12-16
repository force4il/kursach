package track.model.scenario;

import track.model.Model;

public final class AccelerationScenario extends Scenario {

    public AccelerationScenario() {
        super("Разгон", 5);
    }

    @Override
    protected void configure(Model model) {
        model.setPedal(2);
    }

    @Override
    public double expectedX(double t) {
        return t * t;
    }

    @Override
    public double expectedV(double t) {
        return 2 * t;
    }

    @Override
    public double expectedA(double t) {
        return 2;
    }
}