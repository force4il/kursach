package track.ui;

import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.data.xy.XYSeries;
import org.jfree.data.xy.XYSeriesCollection;
import track.Controller;
import track.model.Model;
import track.model.scenario.AutomaticScenario;
import track.model.scenario.Scenario;
import track.model.scenario.ScenarioRegistry;
import track.Storage;

import javax.swing.*;
import java.awt.*;

public final class Scenarios extends JFrame {

    private final Controller.ScenarioRunner runner = new Controller.ScenarioRunner();
    private final JComboBox<Scenario> selector = new JComboBox<>(ScenarioRegistry.values());
    private final JButton start = new JButton("Запустить");
    private final JButton stop = new JButton("Остановить");
    private final JLabel status = new JLabel("Готов");
    private final JTextArea report = new JTextArea();
    private final XYSeries actualX = new XYSeries("Фактическая координата");
    private final XYSeries expectedX = new XYSeries("Теоретическая координата");
    private final XYSeries actualV = new XYSeries("Фактическая скорость");
    private final XYSeries expectedV = new XYSeries("Теоретическая скорость");
    private final XYSeries actualA = new XYSeries("Фактическое ускорение");
    private final XYSeries expectedA = new XYSeries("Теоретическое ускорение");

    private final Timer timer;

    private final Controller controller;
    private final JLabel mainStatus = new JLabel("Основная модель: —");

    private Scenario current;

    public Scenarios(JFrame parent, Controller controller) {
        super("Тестирование физической модели");
        this.controller = controller;

        setSize(1250, 750);

        setLocationRelativeTo(parent);

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT));

        toolbar.add(new JLabel("Сценарий:"));
        toolbar.add(selector);
        toolbar.add(start);
        toolbar.add(stop);
        toolbar.add(status);
        toolbar.add(mainStatus);

        stop.setEnabled(false);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Координата", chart("Координата", "x, м", actualX, expectedX));
        tabs.addTab("Скорость", chart("Скорость", "v, м/с", actualV, expectedV));
        tabs.addTab("Ускорение", chart("Ускорение", "a, м/с²", actualA, expectedA));

        report.setEditable(false);
        report.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        report.setText("Выберите и запустите сценарий.");

        JSplitPane split = new JSplitPane(
                JSplitPane.HORIZONTAL_SPLIT,
                tabs,
                new JScrollPane(report)
        );

        split.setResizeWeight(0.65);

        add(toolbar, BorderLayout.NORTH);
        add(split, BorderLayout.CENTER);

        timer = new Timer(100, e -> refresh());
        start.addActionListener(e -> run());
        stop.addActionListener(e -> stopScenario());
    }

    private ChartPanel chart(String title, String axis, XYSeries actual, XYSeries expected) {
        XYSeriesCollection dataset = new XYSeriesCollection();

        dataset.addSeries(actual);
        dataset.addSeries(expected);

        var chart = ChartFactory.createXYLineChart(title, "Время, с", axis, dataset);
        var renderer = chart.getXYPlot().getRenderer();
        renderer.setSeriesPaint(0, Color.BLUE);
        renderer.setSeriesPaint(1, Color.RED);
        renderer.setSeriesStroke(0, new BasicStroke(2));
        renderer.setSeriesStroke(1, new BasicStroke(2,
                BasicStroke.CAP_BUTT,
                BasicStroke.JOIN_BEVEL,
                0,
                new float[]{6, 6},
                0
                )
        );

        return new ChartPanel(chart);
    }

    private void run() {
        current = (Scenario) selector.getSelectedItem();
        if (current == null)
            return;

        clearSeries();

        report.setText("Выполняется тестирование...");
        runner.start(current);
        start.setEnabled(false);
        stop.setEnabled(true);
        selector.setEnabled(false);
        status.setText("Выполняется");
        timer.start();
    }

    private void refresh() {
        Model.State main = controller.state();
        mainStatus.setText(String.format(
                "Основная: t=%.2f с, x=%.1f м, v=%.1f м/с",
                main.time(), main.x(), main.speed()
        ));
        updateGraphs();

        Model.State state = runner.state();

        status.setText(String.format("Время: %.2f с", state.time()));
        if (!runner.running()) {
            timer.stop();
            restoreControls();
            if (runner.error() != null) {
                status.setText("Ошибка");
                report.setText(runner.error().toString());
            } else if (runner.completed()) {
                status.setText("Завершён");
                report.setText(current.report(state));
            } else {
                status.setText("Остановлен");
                report.setText("Тестирование прервано.");
            }
        }
    }

    private void updateGraphs() {
        XYSeries[] all = {actualX, expectedX, actualV, expectedV, actualA, expectedA};
        for (XYSeries series : all) {
            series.setNotify(false);
            series.clear();
        }

        for (Storage.TrendPoint point : runner.points()) {
            double t = point.time();

            actualX.add(t, point.x());
            actualV.add(t, point.speed());
            actualA.add(t, point.acceleration());

            if (!(current instanceof AutomaticScenario)) {
                expectedX.add(t, current.expectedX(t));
                expectedV.add(t, current.expectedV(t));
                expectedA.add(t, current.expectedA(t));
            }
        }

        for (XYSeries series : all)
            series.setNotify(true);
    }

    private void clearSeries() {
        actualX.clear();
        expectedX.clear();

        actualV.clear();
        expectedV.clear();

        actualA.clear();
        expectedA.clear();
    }

    private void restoreControls() {
        start.setEnabled(true);
        stop.setEnabled(false);
        selector.setEnabled(true);
    }

    private void stopScenario() {
        runner.stop();
        refresh();
    }

    @Override
    public void dispose() {
        timer.stop();
        runner.close();
        super.dispose();
    }
}