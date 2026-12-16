package track.model.scenario;

import track.model.Model;

public final class UniformScenario extends Scenario {

    public UniformScenario() {
        super("Равномерное движение", 10);
    }

    @Override
    protected void configure(Model model) {
        model.setV(5);
        model.setPedal(0);
    }

    @Override
    public double expectedX(double t) {
        return 5 * t;
    }

    @Override
    public double expectedV(double t) {
        return 5;
    }

    @Override
    public double expectedA(double t) {
        return 0;
    }
}