package track.ui;

import track.Controller;
import track.model.Model;
import track.model.TrafficLight;

import javax.swing.*;
import java.awt.*;
import java.util.Collections;

public final class LightSettings extends JFrame {

    private final Controller controller;
    private final DefaultListModel<String> model = new DefaultListModel<>();
    private final JList<String> list = new JList<>(model);
    private final Runnable unsubscribe;
    private final JLabel selectedStatus = new JLabel("Выберите светофор");

    public LightSettings(JFrame parent, Controller controller) {
        super("Настройка светофоров");
        this.controller = controller;

        setSize(850, 400);
        setLocationRelativeTo(parent);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JPanel buttons = new JPanel();
        JButton add = new JButton("Добавить");
        JButton edit = new JButton("Изменить");
        JButton remove = new JButton("Удалить");
        JButton toggle = new JButton("Вкл/выкл");

        buttons.add(add);
        buttons.add(edit);
        buttons.add(remove);
        buttons.add(toggle);
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(buttons, BorderLayout.NORTH);
        bottom.add(selectedStatus, BorderLayout.SOUTH);

        add(new JScrollPane(list), BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);
        add.addActionListener(e -> addLight());
        edit.addActionListener(e -> editLight());

        remove.addActionListener(e -> {
            int index = selectedIndex();
            if (index >= 0)
                controller.removeLight(index);
        });

        toggle.addActionListener(e -> {
            int index = selectedIndex();
            if (index >= 0)
                controller.toggleLight(index);
        });

        unsubscribe = controller.subscribe(state -> SwingUtilities.invokeLater(this::refresh));
        refresh();
    }

    private int selectedIndex() {
        int index = list.getSelectedIndex();
        if (index < 0)
            JOptionPane.showMessageDialog(this, "Выберите светофор");

        return index;
    }

    private void refresh() {
        var values = controller.state().lights()
                .stream()
                .map(TrafficLight::description)
                .toList();

        if (!Collections.list(model.elements()).equals(values)) {
            int selected = list.getSelectedIndex();
            model.clear();
            values.forEach(model::addElement);
            if (selected >= 0 && selected < model.size())
                list.setSelectedIndex(selected);
        }

        Model.State st = controller.state();
        int idx = list.getSelectedIndex();
        if (idx >= 0 && idx < st.lights().size()) {
            TrafficLight l = st.lights().get(idx);
            selectedStatus.setText(String.format(
                    "Сейчас: %s, осталось %.1f с (t=%.2f с)",
                    l.phase(st.time()).label(),
                    l.remaining(st.time()),
                    st.time()
            ));
        } else {
            selectedStatus.setText("Выберите светофор (всего: " + st.lights().size() + ")");
        }
    }

    private void addLight() {
        JSpinner distance = spinner(200, 1, 100000);
        JSpinner red = spinner(15, 1, 300);
        JSpinner green = spinner(20, 1, 300);

        JPanel panel = new JPanel(new GridLayout(0, 2, 5, 5));

        panel.add(new JLabel("Расстояние от последнего, м"));
        panel.add(distance);
        panel.add(new JLabel("Красный, с"));
        panel.add(red);
        panel.add(new JLabel("Зелёный, с"));
        panel.add(green);

        int result = JOptionPane.showConfirmDialog(
                this,
                panel,
                "Добавление светофора",
                JOptionPane.OK_CANCEL_OPTION
        );

        if (result == JOptionPane.OK_OPTION)
            controller.addLight(
                    value(distance),
                    value(red),
                    value(green)
            );
    }

    private void editLight() {
        int index = selectedIndex();
        if (index < 0)
            return;

        var lights = controller.state().lights();
        if (index >= lights.size())
            return;

        TrafficLight light = lights.get(index);
        JSpinner position = spinner(light.position(), 1, 100000);
        JSpinner red = spinner(light.red(), 1, 300);
        JSpinner redYellow = spinner(light.redYellow(), 0, 30);
        JSpinner green = spinner(light.green(), 1, 300);
        JSpinner flashGreen = spinner(light.flashGreen(), 0, 30);
        JSpinner yellow = spinner(light.yellow(), 0, 30);

        JPanel panel = new JPanel(new GridLayout(0, 2, 5, 5));
        panel.add(new JLabel("Координата, м"));
        panel.add(position);
        panel.add(new JLabel("Красный, с"));
        panel.add(red);
        panel.add(new JLabel("Красный + жёлтый, с"));
        panel.add(redYellow);
        panel.add(new JLabel("Зелёный, с"));
        panel.add(green);
        panel.add(new JLabel("Мигающий зелёный, с"));
        panel.add(flashGreen);
        panel.add(new JLabel("Жёлтый, с"));
        panel.add(yellow);

        int result = JOptionPane.showConfirmDialog(
                this,
                panel,
                "Редактирование",
                JOptionPane.OK_CANCEL_OPTION
        );

        if (result == JOptionPane.OK_OPTION) {
            try {
                controller.editLight(index,
                        new TrafficLight(
                                value(position),
                                value(red),
                                value(redYellow),
                                value(green),
                                value(flashGreen),
                                value(yellow),
                                light.enabled()
                        )
                );
            } catch (IllegalArgumentException e) {
                JOptionPane.showMessageDialog(this, e.getMessage());
            }
        }
    }

    private JSpinner spinner(double value, double min, double max) {
        return new JSpinner(new SpinnerNumberModel(value, min, Math.max(value, max), 1.0));
    }

    private double value(JSpinner spinner) {
        return ((Number) spinner.getValue()).doubleValue();
    }

    @Override
    public void dispose() {
        unsubscribe.run();
        super.dispose();
    }
}
