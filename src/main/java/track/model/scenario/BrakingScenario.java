package track.model.scenario;

import track.model.Model;

public final class BrakingScenario extends Scenario {

    public BrakingScenario() {
        super("Торможение", 3);
    }

    @Override
    protected void configure(Model model) {
        model.setV(10);
        model.setPedal(-4);
    }

    @Override
    public double expectedX(double t) {
        double movingTime = Math.min(t, 2.5);
        return 10 * movingTime - 2 * movingTime * movingTime;
    }

    @Override
    public double expectedV(double t) {
        return Math.max(0, 10 - 4 * t);
    }

    @Override
    public double expectedA(double t) {
        return t < 2.5 ? -4 : 0;
    }
}