package track.model.scenario;

import track.model.Model;

public final class AutomaticScenario extends Scenario {

    public AutomaticScenario() {
        super("Автопилот", 10);
    }

    @Override
    protected void configure(Model model) {
        model.setAutomatic(true);
    }

    @Override
    public double expectedX(double t) {
        return Double.NaN;
    }

    @Override
    public double expectedV(double t) {
        return Double.NaN;
    }

    @Override
    public double expectedA(double t) {
        return Double.NaN;
    }

    @Override
    public boolean passed(Model.State state) {
        return Math.abs(state.time() - duration()) <= EPS
                && state.violations() == expectedViolations()
                && state.x() > 0
                && state.x() < 150
                && state.speed() >= 0
                && state.speed() <= 15 + EPS;
    }
}