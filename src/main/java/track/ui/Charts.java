package track.ui;

import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.data.xy.XYSeries;
import org.jfree.data.xy.XYSeriesCollection;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.util.List;

import track.Main;
import track.Storage;
import track.Storage.TrendPoint;

public final class Charts extends JFrame {

    private final Main app;
    private final XYSeries speed = new XYSeries("Скорость, м/с");
    private final XYSeries position = new XYSeries("Координата, м");
    private final XYSeries acceleration = new XYSeries("Ускорение, м/с²");
    private final XYSeries distance = new XYSeries("Расстояние, м");
    private final XYSeriesCollection dataset = new XYSeriesCollection();
    private final JCheckBox cbSpeed = new JCheckBox("Скорость", true);
    private final JCheckBox cbPosition = new JCheckBox("Координата", true);
    private final JCheckBox cbAcceleration = new JCheckBox("Ускорение");
    private final JCheckBox cbDistance = new JCheckBox("Расстояние");
    private final JSpinner period = new JSpinner(new SpinnerNumberModel(
                    60, 1, 100000, 10
    ));
    private final JSpinner sample;
    private final Timer timer;
    private List<TrendPoint> loadedPoints;
    private final JCheckBox recordSpeed;
    private final JCheckBox recordPosition;
    private final JCheckBox recordAcceleration;
    private final JCheckBox recordDistance;

    public Charts(JFrame parent, Main app) {
        super("Графики параметров");
        this.app = app;
        recordSpeed = new JCheckBox("Скорость", app.collectSpeed);
        recordPosition = new JCheckBox("Координата", app.collectPosition);
        recordAcceleration = new JCheckBox("Ускорение", app.collectAcceleration);
        recordDistance = new JCheckBox("Расстояние", app.collectDistance);
        sample = new JSpinner(new SpinnerNumberModel(app.sampleInterval, 0.05, 60.0, 0.05));

        setSize(1050, 600);
        setLocationRelativeTo(parent);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        var chart = ChartFactory.createXYLineChart(
                "Параметры автомобиля",
                "Время, с",
                "Значение",
                dataset
        );

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(cbSpeed);
        top.add(cbPosition);
        top.add(cbAcceleration);
        top.add(cbDistance);
        top.add(new JLabel("Период, с:"));
        top.add(period);
        top.add(new JLabel("Интервал, с:"));
        top.add(sample);

        JPanel bottom = new JPanel();
        JButton save = new JButton("Сохранить");
        JButton load = new JButton("Загрузить");
        JButton live = new JButton("Текущие данные");
        JButton clear = new JButton("Очистить");

        bottom.add(save);
        bottom.add(load);
        bottom.add(live);
        bottom.add(clear);

        top.setBorder(BorderFactory.createTitledBorder("Отображение параметров"));
        JPanel recording = new JPanel(new FlowLayout(FlowLayout.LEFT));
        recording.setBorder(BorderFactory.createTitledBorder("Собираемые параметры"));

        recording.add(recordSpeed);
        recording.add(recordPosition);
        recording.add(recordAcceleration);
        recording.add(recordDistance);

        recordSpeed.addActionListener(e -> app.collectSpeed = recordSpeed.isSelected());
        recordPosition.addActionListener(e -> app.collectPosition = recordPosition.isSelected());
        recordAcceleration.addActionListener(e -> app.collectAcceleration =
                recordAcceleration.isSelected()
        );
        recordDistance.addActionListener(e -> app.collectDistance = recordDistance.isSelected());

        JPanel header = new JPanel(new GridLayout(2, 1));
        header.add(top);
        header.add(recording);

        add(header, BorderLayout.NORTH);
        add(new ChartPanel(chart), BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);

        JCheckBox[] boxes = {cbSpeed, cbPosition, cbAcceleration, cbDistance};
        for (JCheckBox box : boxes)
            box.addActionListener(e -> {selectSeries();refresh();});

        period.addChangeListener(e -> refresh());
        sample.addChangeListener(e ->
                app.sampleInterval = ((Number) sample.getValue()).doubleValue()
        );

        save.addActionListener(e -> save());
        load.addActionListener(e -> load());

        live.addActionListener(e -> {loadedPoints = null;refresh();});

        clear.addActionListener(e -> {
            loadedPoints = null;
            app.clearPoints();
            refresh();
        });

        selectSeries();
        refresh();

        timer = new Timer(500, e -> { syncRecordingSettings(); refresh(); });
        timer.start();
    }

    private void selectSeries() {
        dataset.removeAllSeries();
        if (cbSpeed.isSelected())
            dataset.addSeries(speed);

        if (cbPosition.isSelected())
            dataset.addSeries(position);

        if (cbAcceleration.isSelected())
            dataset.addSeries(acceleration);

        if (cbDistance.isSelected())
            dataset.addSeries(distance);
    }

    private List<TrendPoint> points() {
        return loadedPoints != null ? loadedPoints : app.points();
    }

    private void refresh() {
        XYSeries[] series = {speed, position, acceleration, distance};
        for (XYSeries s : series) {
            s.setNotify(false);
            s.clear();
        }

        List<TrendPoint> points = points();
        if (!points.isEmpty()) {
            double end = points.getLast().time();
            double start = end - ((Number) period.getValue()).doubleValue();
            for (TrendPoint p : points) {
                if (p.time() < start)
                    continue;

                addValue(speed, p.time(), p.speed());
                addValue(position, p.time(), p.x());
                addValue(acceleration, p.time(), p.acceleration());
                addValue(distance, p.time(), p.distance() >= 0 ? p.distance() : Double.NaN);
            }
        }

        for (XYSeries s : series)
            s.setNotify(true);
    }

    private void addValue(XYSeries series, double time, double value) {
        if (Double.isFinite(value))
            series.add(time, value);
        else
            series.add(time, (Number) null);
    }

    private void save() {
        List<TrendPoint> data = points();
        if (data.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Нет данных для сохранения");
            return;
        }

        JCheckBox saveX = new JCheckBox("Координата", cbPosition.isSelected());
        JCheckBox saveV = new JCheckBox("Скорость", cbSpeed.isSelected());
        JCheckBox saveA = new JCheckBox("Ускорение", cbAcceleration.isSelected());
        JCheckBox saveD = new JCheckBox("Расстояние", cbDistance.isSelected());

        saveX.setEnabled(data.stream().anyMatch(p -> Double.isFinite(p.x())));
        saveV.setEnabled(data.stream().anyMatch(p -> Double.isFinite(p.speed())));
        saveA.setEnabled(data.stream().anyMatch(p -> Double.isFinite(p.acceleration())));
        saveD.setEnabled(data.stream().anyMatch(p -> Double.isFinite(p.distance())));

        JPanel panel = new JPanel(new GridLayout(0, 1));
        panel.add(saveX);
        panel.add(saveV);
        panel.add(saveA);
        panel.add(saveD);

        int result = JOptionPane.showConfirmDialog(
                this,
                panel,
                "Выберите параметры для сохранения",
                JOptionPane.OK_CANCEL_OPTION
        );

        if (result != JOptionPane.OK_OPTION)
            return;

        int mask = 0;
        if (saveX.isEnabled() && saveX.isSelected())
            mask |= Storage.POSITION;

        if (saveV.isEnabled() && saveV.isSelected())
            mask |= Storage.SPEED;

        if (saveA.isEnabled() && saveA.isSelected())
            mask |= Storage.ACCELERATION;

        if (saveD.isEnabled() && saveD.isSelected())
            mask |= Storage.DISTANCE;

        if (mask == 0) {
            JOptionPane.showMessageDialog(this, "Выберите хотя бы один параметр");
            return;
        }

        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("trends.bin"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION)
            return;

        try {
            Storage.save(chooser.getSelectedFile(), data, mask);
            JOptionPane.showMessageDialog(this, "Данные успешно сохранены");
        } catch (IOException e) {
            showError(e);
        }
    }

    private void load() {
        JFileChooser chooser = new JFileChooser();
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION)
            return;

        try {
            loadedPoints = Storage.load(chooser.getSelectedFile());
            cbPosition.setSelected(loadedPoints.stream().anyMatch(p -> Double.isFinite(p.x())));
            cbSpeed.setSelected(loadedPoints.stream().anyMatch(p -> Double.isFinite(p.speed())));
            cbAcceleration.setSelected(loadedPoints.stream().anyMatch(p -> Double.isFinite(p.acceleration())));
            cbDistance.setSelected(loadedPoints.stream().anyMatch(p -> Double.isFinite(p.distance())));

            selectSeries();
            refresh();
        } catch (IOException e) {
            showError(e);
        }
    }

    private void showError(Exception e) {
        JOptionPane.showMessageDialog(
                this,
                e.getMessage(),
                "Ошибка",
                JOptionPane.ERROR_MESSAGE
        );
    }

    @Override
    public void dispose() {
        timer.stop();
        super.dispose();
    }

    private void syncRecordingSettings() {
        recordSpeed.setSelected(app.collectSpeed);
        recordPosition.setSelected(app.collectPosition);
        recordAcceleration.setSelected(app.collectAcceleration);
        recordDistance.setSelected(app.collectDistance);

        if (Double.compare(((Number) sample.getValue()).doubleValue(), app.sampleInterval) != 0)
            sample.setValue(app.sampleInterval);
    }
}
