package track.model.scenario;

import track.model.Model;

public abstract class Scenario {

    public static final double EPS = 1e-6;

    private final String title;
    private final double duration;

    protected Scenario(String title, double duration) {
        this.title = title;
        this.duration = duration;
    }

    public double duration() {
        return duration;
    }

    @Override
    public String toString() {
        return title;
    }

    public final void setup(Model model) {
        model.reset();
        configure(model);
    }

    protected abstract void configure(Model model);

    public abstract double expectedX(double t);

    public abstract double expectedV(double t);

    public abstract double expectedA(double t);

    public int expectedViolations() {
        return 0;
    }

    public boolean passed(Model.State state) {
        return Math.abs(state.time() - duration) <= EPS
                && state.violations() == expectedViolations()
                && Math.abs(state.x() - expectedX(duration)) <= EPS
                && Math.abs(state.speed() - expectedV(duration)) <= EPS
                && Math.abs(state.acceleration() - expectedA(duration)) <= EPS;
    }

    public String report(Model.State state) {
        String result = passed(state) ? "ТЕСТ ПРОЙДЕН" : "ТЕСТ НЕ ПРОЙДЕН";
        if (this instanceof AutomaticScenario)
            return String.format("""
                        Сценарий: %s
    
                        Ожидаемые условия:
                        0 < x < 150 м
                        0 <= v <= 15 м/с
                        Нарушений: 0
    
                        Фактические результаты:
                        Время: %.2f с
                        Координата: %.6f м
                        Скорость: %.6f м/с
                        Ускорение: %.6f м/с²
                        Нарушений: %d
    
                        Результат: %s
                        """,
                    title,
                    state.time(),
                    state.x(),
                    state.speed(),
                    state.acceleration(),
                    state.violations(),
                    result
            );

        return String.format("""
                    Сценарий: %s
    
                    Ожидаемые результаты:
                    Время: %.2f с
                    Координата: %.6f м
                    Скорость: %.6f м/с
                    Ускорение: %.6f м/с²
                    Нарушений: %d
    
                    Фактические результаты:
                    Время: %.2f с
                    Координата: %.6f м
                    Скорость: %.6f м/с
                    Ускорение: %.6f м/с²
                    Нарушений: %d
    
                    Абсолютные погрешности:
                    Координата: %.3e м
                    Скорость: %.3e м/с
                    Ускорение: %.3e м/с²
    
                    Результат: %s
                    """,
                title,
                duration,
                expectedX(duration),
                expectedV(duration),
                expectedA(duration),
                expectedViolations(),

                state.time(),
                state.x(),
                state.speed(),
                state.acceleration(),
                state.violations(),

                Math.abs(state.x() - expectedX(duration)),
                Math.abs(state.speed() - expectedV(duration)),
                Math.abs(state.acceleration() - expectedA(duration)),
                result
        );
    }
}