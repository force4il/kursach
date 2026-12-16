package track.ui;

import track.Controller;
import track.model.Model;

import javax.swing.*;
import java.awt.*;

public final class ControlPanel extends JPanel {

    private final Controller controller;

    private final JLabel time = new JLabel();
    private final JLabel position = new JLabel();
    private final JLabel speed = new JLabel();
    private final JLabel acceleration = new JLabel();
    private final JLabel distance = new JLabel();
    private final JLabel violations = new JLabel();

    private final JButton start = new JButton("Старт");
    private final JButton pause = new JButton("Пауза");

    private final JCheckBox automatic = new JCheckBox("Автопилот");

    private final JSlider pedal = new JSlider(-4, 2, 0);

    public ControlPanel(Controller controller) {
        this.controller = controller;
        setLayout(new BorderLayout(5, 5));
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));

        JButton reset = new JButton("Сброс");
        JButton gas = new JButton("Газ");
        JButton brake = new JButton("Тормоз");
        JButton neutral = new JButton("Нейтраль");

        buttons.add(start);
        buttons.add(pause);
        buttons.add(reset);
        buttons.add(gas);
        buttons.add(brake);
        buttons.add(neutral);
        buttons.add(automatic);

        pedal.setMajorTickSpacing(1);
        pedal.setPaintTicks(true);
        pedal.setPaintLabels(true);

        buttons.add(new JLabel("Ускорение:"));
        buttons.add(pedal);

        start.addActionListener(e -> controller.start());
        pause.addActionListener(e -> controller.pause());

        reset.addActionListener(e -> {
            pedal.setValue(0);
            controller.reset();
        });

        gas.addActionListener(e -> setPedal(2));
        brake.addActionListener(e -> setPedal(-4));
        neutral.addActionListener(e -> setPedal(0));

        automatic.addActionListener(e -> controller.setAutomatic(automatic.isSelected()));

        pedal.addChangeListener(e -> controller.setPedal(pedal.getValue()));

        JPanel status = new JPanel(new GridLayout(1, 6, 8, 8));

        status.setBorder(BorderFactory.createEmptyBorder(10, 5, 10, 5));

        status.add(time);
        status.add(position);
        status.add(speed);
        status.add(acceleration);
        status.add(distance);
        status.add(violations);

        speed.setFont(new Font("SansSerif", Font.BOLD, 18));

        add(buttons, BorderLayout.NORTH);
        add(status, BorderLayout.SOUTH);
    }

    public void setPedal(int value) {
        if (!automatic.isSelected())
            pedal.setValue(value);
    }

    public void update(Model.State state) {
        time.setText(String.format("Время: %.1f с", state.time()));
        position.setText(String.format("Координата: %.1f м", state.x()));
        speed.setText(String.format("%.1f км/ч", state.speed() * 3.6));
        acceleration.setText(String.format("Ускорение: %.1f м/с²", state.acceleration()));
        distance.setText(
                state.distance() < 0
                        ? "Светофоров нет"
                        : String.format(
                        "До светофора: %.1f м",
                        state.distance()
                )
        );
        violations.setText("Нарушения: " + state.violations());
        automatic.setSelected(state.automatic());
        pedal.setEnabled(!state.automatic());
        start.setEnabled(!state.running());
        pause.setEnabled(state.running());
    }
}
