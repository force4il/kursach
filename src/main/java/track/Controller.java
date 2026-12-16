package track;

import track.model.Model;
import track.model.TrafficLight;
import track.model.scenario.Scenario;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.function.Consumer;

public final class Controller implements AutoCloseable {

    private static final double DT = 0.05;
    private final Model model = new Model();
    private final ScheduledExecutorService worker = Executors.newSingleThreadScheduledExecutor();
    private final List<Consumer<Model.State>> listeners = new CopyOnWriteArrayList<>();
    private final List<Consumer<Model.Event>> eventListeners = new CopyOnWriteArrayList<>();
    private final List<Model.Event> events = new ArrayList<>();
    private volatile Model.State state = model.state();

    public static final class ScenarioRunner implements AutoCloseable {

        private static final double DT = 0.05;
        private final ScheduledExecutorService executor =
                Executors.newSingleThreadScheduledExecutor(r -> {
                    Thread thread = new Thread(r, "scenario-runner");
                    thread.setDaemon(true);
                    return thread;
                });

        private Model model = new Model();
        private final List<Storage.TrendPoint> points = new ArrayList<>();
        private ScheduledFuture<?> task;

        private boolean running;
        private boolean completed;
        private boolean closed;

        private double duration;

        private RuntimeException error;

        public synchronized void start(Scenario scenario) {
            if (closed)
                throw new IllegalStateException("Исполнитель закрыт");

            stop();
            model = new Model();
            scenario.setup(model);
            duration = scenario.duration();
            points.clear();

            error = null;
            completed = false;
            running = true;

            model.setRunning(true);
            collect();
            task = executor.scheduleAtFixedRate(this::tick, 50, 50, TimeUnit.MILLISECONDS);
        }

        private synchronized void tick() {
            if (!running)
                return;

            try {
                double remaining = duration - model.state().time();

                if (remaining > 1e-9) {
                    model.step(Math.min(DT, remaining));
                    collect();
                }

                if (model.state().time() >= duration - 1e-9) {
                    completed = true;
                    stop();
                }

            } catch (RuntimeException e) {
                error = e;
                stop();
            }
        }

        private void collect() {
            Model.State state = model.state();
            points.add(new Storage.TrendPoint(
                    state.time(),
                    state.x(),
                    state.speed(),
                    state.acceleration(),
                    state.distance()
            ));
        }

        public synchronized void stop() {
            running = false;
            model.setRunning(false);
            if (task != null) {
                task.cancel(false);
                task = null;
            }
        }

        public synchronized boolean running() {
            return running;
        }

        public synchronized boolean completed() {
            return completed;
        }

        public synchronized RuntimeException error() {
            return error;
        }

        public synchronized List<Storage.TrendPoint> points() {
            return List.copyOf(points);
        }

        public synchronized Model.State state() {
            return model.state();
        }

        @Override
        public synchronized void close() {
            closed = true;
            stop();
            executor.shutdownNow();
        }
    }

    public Controller() {
        worker.scheduleAtFixedRate(this::tick, 0, 50, TimeUnit.MILLISECONDS);
    }

    private void tick() {
        if (!model.running())
            return;

        try {
            for (Model.Event event : model.step(DT))
                addEvent(event);

            publish();
        } catch (RuntimeException e) {
            model.setRunning(false);
            addEvent(new Model.Event(model.state().time(), "Ошибка моделирования", e.toString()));
            publish();
        }
    }

    private void publish() {
        state = model.state();
        for (Consumer<Model.State> listener : listeners) {
            try {
                listener.accept(state);
            } catch (RuntimeException e) {
                e.printStackTrace();
            }
        }
    }

    public Runnable subscribe(Consumer<Model.State> listener) {
        listeners.add(listener);
        return () -> listeners.remove(listener);
    }

    public Runnable subscribeEvents(Consumer<Model.Event> listener) {
        eventListeners.add(listener);
        return () -> eventListeners.remove(listener);
    }

    public void command(Consumer<Model> command) {
        worker.execute(() -> {
            try {
                command.accept(model);
                publish();
            } catch (RuntimeException e) {
                addEvent(new Model.Event(
                        model.state().time(),
                        "Ошибка",
                        e.getMessage()
                ));
            }
        });
    }

    public void start() {
        command(m -> {
            m.setRunning(true);
            log("Старт", "Моделирование запущено");
        });
    }

    public void pause() {
        command(m -> {
            m.setRunning(false);
            log("Пауза", "Моделирование приостановлено");
        });
    }

    public void reset() {
        command(m -> {
            m.reset();
            log("Сброс", "Модель сброшена");
        });
    }

    public void setAutomatic(boolean enabled) {
        command(m -> {
            m.setAutomatic(enabled);
            log("Автопилот", enabled ? "Включён" : "Выключен");
        });
    }

    public void setPedal(double value) {
        command(m -> m.setPedal(value));
    }

    public void addLight(double distance, double red, double green) {
        command(m -> {
            m.addLight(distance, red, green);
            log("Светофор", "Добавлен новый светофор");
        });
    }

    public void editLight(int index, TrafficLight light) {
        command(m -> {
            m.editLight(index, light);
            log("Светофор", "Параметры изменены");
        });
    }

    public void removeLight(int index) {
        command(m -> {
            m.removeLight(index);
            log("Светофор", "Светофор удалён");
        });
    }

    public void toggleLight(int index) {
        command(m -> {
            m.toggleLight(index);
            log("Светофор", "Состояние изменено");
        });
    }

    private void log(String type, String description) {
        addEvent(new Model.Event(model.state().time(), type, description));
    }

    private void addEvent(Model.Event event) {
        synchronized (events) {
            events.add(event);

            if (events.size() > 20000)
                events.removeFirst();
        }

        for (Consumer<Model.Event> listener : eventListeners) {
            try {
                listener.accept(event);
            } catch (RuntimeException e) {
                e.printStackTrace();
            }
        }
    }

    public List<Model.Event> events() {
        synchronized (events) {
            return List.copyOf(events);
        }
    }

    public void clearEvents() {
        synchronized (events) {
            events.clear();
        }
    }

    public Model.State state() {
        return state;
    }

    @Override
    public void close() {
        worker.shutdownNow();
        listeners.clear();
        eventListeners.clear();
    }
}
