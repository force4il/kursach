package track;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import track.model.scenario.ScenarioRegistry;

import java.nio.file.Path;
import java.nio.file.Files;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class ControllerTest {

    @TempDir
    Path tempDir;

    @Test
    void controllerPublishes() throws Exception {
        try (Controller controller = new Controller()) {
            CountDownLatch latch = new CountDownLatch(1);
            controller.subscribe(state -> {
                if (state.time() > 0)
                    latch.countDown();
            });

            controller.start();
            assertTrue(latch.await(2, TimeUnit.SECONDS));
        }
    }

    @Test
    void controllerEvents() throws Exception {
        try (Controller controller = new Controller()) {
            CountDownLatch latch = new CountDownLatch(1);
            controller.subscribeEvents(event -> {
                if (event.type().equals("Автопилот"))
                    latch.countDown();
            });

            controller.setAutomatic(true);
            assertTrue(latch.await(2, TimeUnit.SECONDS));
        }
    }

    @Test
    void binaryRoundTrip() throws IOException {
        var file = tempDir.resolve("trends.bin").toFile();
        var points = List.of(
                new Storage.TrendPoint(0, 0, 0, 0, 150),
                new Storage.TrendPoint(1, 5, 3, 2, 145)
        );
        Storage.save(file, points);
        assertEquals(points, Storage.load(file));

        var partial = tempDir.resolve("selected.bin").toFile();
        var one = List.of(new Storage.TrendPoint(1, 10, 5, 2, 140));
        Storage.save(partial, one, Storage.POSITION | Storage.SPEED);

        var loaded = Storage.load(partial).getFirst();
        assertEquals(1, loaded.time(), 1e-9);
        assertEquals(10, loaded.x(), 1e-9);
        assertEquals(5, loaded.speed(), 1e-9);
        assertTrue(Double.isNaN(loaded.acceleration()));
        assertTrue(Double.isNaN(loaded.distance()));
    }

    @Test
    void invalidStorageInput() throws IOException {
        Path badFormat = tempDir.resolve("bad.bin");
        Files.write(badFormat, new byte[]{1, 2, 3, 4});

        assertThrows(IOException.class, () -> Storage.load(badFormat.toFile()));
        assertThrows(IOException.class, () -> Storage.save(tempDir.resolve("x.bin").toFile(),
                List.of(), 0));
    }

    @Test
    void selectedParametersRoundTrip() throws IOException {
        var file = tempDir.resolve("selected.bin").toFile();
        var points = List.of(new Storage.TrendPoint(1, 10, 5, 2, 140));
        Storage.save(file, points, Storage.POSITION | Storage.SPEED);

        var loaded = Storage.load(file);

        assertEquals(1, loaded.size());

        var point = loaded.getFirst();

        assertEquals(1, point.time(), 1e-9);
        assertEquals(10, point.x(), 1e-9);
        assertEquals(5, point.speed(), 1e-9);
        assertTrue(Double.isNaN(point.acceleration()));
        assertTrue(Double.isNaN(point.distance()));
    }

    @Test
    void unsubscribeListener() throws Exception {
        try (Controller controller = new Controller()) {
            CountDownLatch latch = new CountDownLatch(1);
            Runnable unsubscribe = controller.subscribe(state -> latch.countDown());
            unsubscribe.run();
            controller.start();

            assertFalse(latch.await(300, TimeUnit.MILLISECONDS));
        }
    }

    @Test
    void scenarioRunnerStop() throws Exception {
        try (Controller.ScenarioRunner runner = new Controller.ScenarioRunner()) {
            runner.start(ScenarioRegistry.ACCELERATION);
            Thread.sleep(200);
            runner.stop();
            double time = runner.state().time();
            Thread.sleep(200);

            assertFalse(runner.running());
            assertFalse(runner.completed());
            assertEquals(time, runner.state().time(), 1e-9);
        }
    }
}
