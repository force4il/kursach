package track.model;

public record TrafficLight(
        double position,
        double red,
        double redYellow,
        double green,
        double flashGreen,
        double yellow,
        boolean enabled
) {

    public enum Phase {
        RED("Красный"),
        RED_YELLOW("Красный + жёлтый"),
        GREEN("Зелёный"),
        FLASH_GREEN("Мигающий зелёный"),
        YELLOW("Жёлтый"),
        OFF("Отключён");

        private final String label;

        Phase(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }
    }

    public TrafficLight {
        if (!Double.isFinite(position) || position <= 0)
            throw new IllegalArgumentException("Некорректная позиция");

        double[] durations = {red, redYellow, green, flashGreen, yellow};
        for (double duration : durations)
            if (!Double.isFinite(duration) || duration < 0)
                throw new IllegalArgumentException("Некорректное время фазы");

        if (red <= 0 || green <= 0 || !Double.isFinite(red + redYellow + green + flashGreen + yellow))
            throw new IllegalArgumentException("Некорректный цикл");
    }

    public static TrafficLight of(double position, double red, double green) {
        return new TrafficLight(
                position, red, 2, green, 3, 3, true
        );
    }

    public double cycle() {
        return red + redYellow + green + flashGreen + yellow;
    }

    public Phase phase(double time) {
        if (!enabled)
            return Phase.OFF;

        double t = time % cycle();
        if (t < red)
            return Phase.RED;

        t -= red;
        if (t < redYellow)
            return Phase.RED_YELLOW;

        t -= redYellow;
        if (t < green)
            return Phase.GREEN;

        t -= green;
        if (t < flashGreen)
            return Phase.FLASH_GREEN;

        return Phase.YELLOW;
    }

    public double remaining(double time) {
        double t = time % cycle();
        return switch (phase(time)) {
            case RED -> red - t;
            case RED_YELLOW -> red + redYellow - t;
            case GREEN -> red + redYellow + green - t;
            case FLASH_GREEN -> red + redYellow + green + flashGreen - t;
            case YELLOW -> cycle() - t;
            case OFF -> 0;
        };
    }

    public TrafficLight withEnabled(boolean enabled) {
        return new TrafficLight(position, red, redYellow, green, flashGreen, yellow, enabled);
    }

    public String description() {
        return String.format(
                "%.0f м | К: %.0f | КЖ: %.0f | З: %.0f | МЗ: %.0f | Ж: %.0f | %s",
                position, red, redYellow, green,
                flashGreen, yellow,
                enabled ? "Включён" : "Выключен"
        );
    }
}
