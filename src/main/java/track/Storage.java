package track;

import java.io.*;
import java.util.ArrayList;
import java.util.List;

public final class Storage {

    private static final int OLD_FORMAT = 0x54524B31;
    private static final int FORMAT = 0x54524B32;
    public static final int POSITION = 1;
    public static final int SPEED = 2;
    public static final int ACCELERATION = 4;
    public static final int DISTANCE = 8;
    public static final int ALL = POSITION | SPEED | ACCELERATION | DISTANCE;
    private static final int MAX_POINTS = 1_000_000;

    public record TrendPoint(
            double time,
            double x,
            double speed,
            double acceleration,
            double distance
    ) {}

    private Storage() {}

    public static void save(File file, List<TrendPoint> points) throws IOException {
        save(file, points, ALL);
    }

    public static void save(File file, List<TrendPoint> points, int mask) throws IOException {
        validateMask(mask);
        if (points.size() > MAX_POINTS)
            throw new IOException("Слишком много точек");

        try (DataOutputStream out = new DataOutputStream(
                new BufferedOutputStream(new FileOutputStream(file)))) {

            out.writeInt(FORMAT);
            out.writeInt(mask);
            out.writeInt(points.size());

            for (TrendPoint point : points) {
                out.writeDouble(point.time());
                if ((mask & POSITION) != 0)
                    out.writeDouble(point.x());

                if ((mask & SPEED) != 0)
                    out.writeDouble(point.speed());

                if ((mask & ACCELERATION) != 0)
                    out.writeDouble(point.acceleration());

                if ((mask & DISTANCE) != 0)
                    out.writeDouble(point.distance());
            }
        }
    }

    public static List<TrendPoint> load(File file) throws IOException {
        try (DataInputStream in = new DataInputStream(
                new BufferedInputStream(new FileInputStream(file)))) {

            int format = in.readInt();
            int mask;
            if (format == OLD_FORMAT) {
                mask = ALL;
            } else if (format == FORMAT) {
                mask = in.readInt();
                validateMask(mask);
            } else {
                throw new IOException("Неверный формат файла");
            }

            int count = in.readInt();
            if (count < 0 || count > MAX_POINTS)
                throw new IOException("Некорректное количество точек");

            List<TrendPoint> points = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                double time = in.readDouble();
                double x = readValue(in, mask, POSITION);
                double speed = readValue(in, mask, SPEED);
                double acceleration = readValue(in, mask, ACCELERATION);
                double distance = readValue(in, mask, DISTANCE);

                points.add(new TrendPoint(time, x, speed, acceleration, distance));
            }

            if (in.read() != -1)
                throw new IOException("Лишние данные в файле");

            return points;
        }
    }

    private static double readValue(DataInputStream in, int mask, int parameter) throws IOException {
        return (mask & parameter) != 0 ? in.readDouble() : Double.NaN;
    }

    private static void validateMask(int mask) throws IOException {
        if (mask == 0 || (mask & ~ALL) != 0)
            throw new IOException("Некорректный набор параметров");
    }
}