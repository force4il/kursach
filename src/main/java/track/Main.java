package track;

import com.formdev.flatlaf.FlatDarkLaf;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import track.Storage.TrendPoint;
import track.model.Model;
import track.ui.*;

public final class Main {

    final Controller controller = new Controller();
    private final JFrame frame = new JFrame("Track — цифровая модель автомобиля");
    private final Road road = new Road();
    private final ControlPanel controls = new ControlPanel(controller);
    private final JPanel signals = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 5));
    private final List<SignalIndicator> indicators = new ArrayList<>();
    final List<TrendPoint> points = new ArrayList<>();
    public double sampleInterval = 0.5;
    private double lastSampleTime = -1;
    private double lastModelTime = 0;

    private Runnable unsubscribe;

    public boolean collectSpeed = true;
    public boolean collectPosition = true;
    public boolean collectAcceleration = true;
    public boolean collectDistance = true;

    private Charts charts;
    private Events events;
    private LightSettings lightSettings;
    private Scenarios scenarios;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            FlatDarkLaf.setup();
            new Main().show();
        });
    }

    private void show() {
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                if (unsubscribe != null)
                    unsubscribe.run();

                for (Window window : Window.getWindows())
                    if (window != frame)
                        window.dispose();

                controller.close();
            }
        });

        JPanel root = new JPanel(new BorderLayout(8, 8));

        root.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        root.add(controls, BorderLayout.NORTH);
        root.add(road, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout());

        JScrollPane scroll = new JScrollPane(signals);

        scroll.setPreferredSize(new Dimension(100, 195));

        bottom.add(scroll, BorderLayout.CENTER);

        JPanel navigation = new JPanel();

        navigation.add(button("Светофоры", () ->
                lightSettings = openOrFocus(lightSettings, () -> new LightSettings(frame, controller))));

        navigation.add(button("Графики", () ->
                charts = openOrFocus(charts, () -> new Charts(frame, this))));

        navigation.add(button("События", () ->
                events = openOrFocus(events, () -> new Events(frame, controller))));

        navigation.add(button("Тестовые сценарии", () ->
                scenarios = openOrFocus(scenarios, () -> new Scenarios(frame, controller))));

        bottom.add(navigation, BorderLayout.SOUTH);

        root.add(bottom, BorderLayout.SOUTH);

        frame.setContentPane(root);
        frame.setSize(1280, 780);
        frame.setLocationRelativeTo(null);

        installKeyboard();

        unsubscribe = controller.subscribe(state -> SwingUtilities.invokeLater(() -> update(state)));

        update(controller.state());

        frame.setVisible(true);
    }

    private JButton button(String title, Runnable action) {
        JButton button = new JButton(title);
        button.addActionListener(e -> action.run());
        return button;
    }

    private <T extends JFrame> T openOrFocus(T existing, Supplier<T> creator) {
        if (existing != null && existing.isDisplayable()) {
            if (existing.getState() == Frame.ICONIFIED)
                existing.setState(Frame.NORMAL);

            existing.toFront();
            existing.requestFocus();
            return existing;
        }

        T created = creator.get();
        created.setVisible(true);
        return created;
    }

    private void update(Model.State state) {
        controls.update(state);
        road.setState(state);

        collect(state);

        while (indicators.size() < state.lights().size()) {
            int idx = indicators.size();
            SignalIndicator indicator = new SignalIndicator(
                    idx,
                    (i, time, oldPhase, newPhase) -> {
                        if (i < indicators.size()) {
                            indicators.get(i).setToolTipText(
                                    String.format(
                                            "%.2f с: %s -> %s",
                                            time,
                                            oldPhase.label(),
                                            newPhase.label()
                                    )
                            );
                        }
                    }
            );

            indicators.add(indicator);
            signals.add(indicator);
        }

        while (indicators.size() > state.lights().size())
            signals.remove(indicators.removeLast());

        for (SignalIndicator indicator : indicators)
            indicator.update(state);

        signals.revalidate();
        signals.repaint();
    }

    private void collect(Model.State state) {
        if (state.time() < lastModelTime)
            clearPoints();

        lastModelTime = state.time();
        if (state.time() <= 0)
            return;

        if (!collectSpeed && !collectPosition && !collectAcceleration && !collectDistance)
            return;

        if (lastSampleTime >= 0 && state.time() - lastSampleTime < sampleInterval - 1e-8)
            return;

        points.add(new TrendPoint(
                state.time(),
                collectPosition ? state.x() : Double.NaN,
                collectSpeed ? state.speed() : Double.NaN,
                collectAcceleration ? state.acceleration() : Double.NaN,
                collectDistance ? state.distance() : Double.NaN
        ));

        lastSampleTime = state.time();
    }

    public List<TrendPoint> points() {
        return List.copyOf(points);
    }

    public void clearPoints() {
        points.clear();
        lastSampleTime = -1;
    }

    private void installKeyboard() {
        bind(KeyEvent.VK_W, "gas", () -> controls.setPedal(2));
        bind(KeyEvent.VK_UP, "gasUp", () -> controls.setPedal(2));
        bind(KeyEvent.VK_S, "brake", () -> controls.setPedal(-4));
        bind(KeyEvent.VK_DOWN, "brakeDown", () -> controls.setPedal(-4));
        bind(KeyEvent.VK_SPACE, "neutral", () -> controls.setPedal(0));
    }

    private void bind(int key, String name, Runnable action) {
        JRootPane root = frame.getRootPane();
        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key, 0), name);
        root.getActionMap().put(name, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                action.run();
            }
        });
    }
}
