package track.model;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import track.model.TrafficLight.Phase;

public final class Model {

    public record State(
            double time,
            double x,
            double speed,
            double acceleration,
            double distance,
            int violations,
            List<TrafficLight> lights,
            boolean automatic,
            boolean running
    ) {}

    public record Event(double time, String type, String description) {

        public String format() {
            return String.format("[%7.2f с] %-20s %s", time, type, description);
        }
    }

    private double time;
    private double x;
    private double v;
    private double a;
    private double pedal;

    private int violations;

    private boolean automatic;
    private boolean running;

    private final List<TrafficLight> lights = new ArrayList<>();

    public Model() {
        lights.add(TrafficLight.of(150, 15, 20));
        lights.add(TrafficLight.of(350, 20, 15));
        lights.add(TrafficLight.of(600, 12, 22));
    }

    public State state() {
        double distance = lights.stream()
                .filter(light -> light.position() > x)
                .mapToDouble(light -> light.position() - x)
                .min()
                .orElse(-1);

        return new State(
                time, x, v, a, distance,
                violations, List.copyOf(lights),
                automatic, running
        );
    }

    public List<Event> step(double dt) {
        if (!Double.isFinite(dt) || dt <= 0)
            throw new IllegalArgumentException("Некорректный шаг");

        List<Event> events = new ArrayList<>();

        double oldX = x;
        double oldTime = time;
        double oldV = v;

        a = automatic ? automaticAcceleration() : pedal;

        double movingTime = dt;

        if (a < 0 && v + a * dt < 0)
            movingTime = v / -a;

        x += Math.max(0, v * movingTime + a * movingTime * movingTime / 2);
        v = Math.max(0, v + a * dt);
        time += dt;

        for (TrafficLight light : lights) {
            Phase before = light.phase(oldTime);
            Phase after = light.phase(time);
            if (before != after) {
                events.add(new Event(time, "Смена фазы",
                        String.format(
                                "Светофор %.0f м: %s -> %s",
                                light.position(),
                                before.label(),
                                after.label()
                        )
                ));
            }

            if (oldX < light.position() && x >= light.position()) {
                double distance = light.position() - oldX;
                double crossingTime = crossingTime(distance, oldV, a);
                double crossing = oldTime + crossingTime;
                Phase phase = light.phase(crossing);
                if (phase == Phase.RED || phase == Phase.RED_YELLOW) {
                    violations++;
                    events.add(new Event(crossing, "Нарушение",
                            String.format(
                                    "Проезд на красный: %.0f м",
                                    light.position()
                            )
                    ));
                }
            }
        }

        if (v == 0 && a < 0)
            a = 0;

        return events;
    }

    private double crossingTime(double distance, double speed, double acceleration) {
        if (Math.abs(acceleration) < 1e-9)
            return distance / speed;

        double d = speed * speed + 2 * acceleration * distance;
        return 2 * distance / (speed + Math.sqrt(Math.max(0, d)));
    }

    private double automaticAcceleration() {
        double targetSpeed = 15;
        for (TrafficLight light : lights) {
            if (!light.enabled() || light.position() < x)
                continue;

            double distance = light.position() - x;
            Phase phase = light.phase(time);
            boolean canPass = phase == Phase.GREEN
                    && light.remaining(time)
                    > distance / Math.max(1, v) + 2;

            if (!canPass)
                targetSpeed = Math.min(targetSpeed, Math.sqrt(6 * Math.max(0, distance - 1)));

            break;
        }

        return Math.max(
                -4,
                Math.min(2, (targetSpeed - v) * 2)
        );
    }

    public void addLight(double distance, double red, double green) {
        if (!Double.isFinite(distance) || distance <= 0)
            throw new IllegalArgumentException("Некорректное расстояние");

        double lastPosition = lights.stream()
                .mapToDouble(TrafficLight::position)
                .max()
                .orElse(0);

        lights.add(TrafficLight.of(lastPosition + distance, red, green));
    }

    public void editLight(int index, TrafficLight light) {
        lights.set(index, light);
        lights.sort(Comparator.comparingDouble(TrafficLight::position));
    }

    public List<TrafficLight> lights() {
        return List.copyOf(lights);
    }

    public void removeLight(int index) {
        lights.remove(index);
    }

    public void toggleLight(int index) {
        TrafficLight light = lights.get(index);
        lights.set(index, light.withEnabled(!light.enabled()));
    }

    public void reset() {
        time = 0;
        x = 0;
        v = 0;
        a = 0;
        pedal = 0;

        violations = 0;
        running = false;
        automatic = false;
    }

    public void setPedal(double pedal) {
        if (!Double.isFinite(pedal))
            throw new IllegalArgumentException("Некорректное ускорение");

        this.pedal = Math.max(-4, Math.min(2, pedal));
    }

    public void setAutomatic(boolean automatic) {
        this.automatic = automatic;
    }

    public void setRunning(boolean running) {
        this.running = running;
    }

    public boolean running() {
        return running;
    }


    public void setX(double x) {
        this.x = x;
    }

    public void setV(double v) {
        this.v = v;
    }
}
