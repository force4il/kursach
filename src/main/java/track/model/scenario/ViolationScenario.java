package track.model.scenario;

import track.model.Model;

public final class ViolationScenario extends Scenario {

    public ViolationScenario() {
        super("Проезд на красный", 1.2);
    }

    @Override
    protected void configure(Model model) {
        model.setX(148);
        model.setV(15);
        model.setPedal(0);
    }

    @Override
    public double expectedX(double t) {
        return 148 + 15 * t;
    }

    @Override
    public double expectedV(double t) {
        return 15;
    }

    @Override
    public double expectedA(double t) {
        return 0;
    }

    @Override
    public int expectedViolations() {
        return 1;
    }
}