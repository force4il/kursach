package track.ui;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

import track.model.TrafficLight;
import track.model.TrafficLight.Phase;
import track.model.Model;

public final class SignalIndicator extends JPanel {

    @FunctionalInterface
    public interface PhaseListener {
        void phaseChanged(int index, double time, Phase oldPhase, Phase newPhase);
    }

    public record HistoryEntry(double time, Phase phase) {}
    private final int index;
    private final List<HistoryEntry> history = new ArrayList<>();
    private PhaseListener listener;
    private TrafficLight light;
    private Phase phase;

    private double time;
    private double remaining;

    public SignalIndicator(int index) {
        this.index = index;
        setPreferredSize(new Dimension(180, 160));
        setBorder(BorderFactory.createTitledBorder("Светофор №" + (index + 1)));
        addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2)
                    showHistory();
            }
        });
    }

    public SignalIndicator(int index, PhaseListener listener) {
        this(index);
        this.listener = listener;
    }

    public void update(Model.State state) {
        if (index >= state.lights().size())
            return;

        TrafficLight current = state.lights().get(index);
        if (!current.equals(light) || state.time() < time) {
            history.clear();
            phase = null;
        }

        light = current;
        time = state.time();

        Phase next = light.phase(time);
        remaining = light.remaining(time);
        if (phase != next) {
            history.add(new HistoryEntry(time, next));
            if (history.size() > 1000)
                history.removeFirst();

            if (listener != null && phase != null)
                listener.phaseChanged(index, time, phase, next);

            phase = next;
        }

        repaint();
    }

    public List<HistoryEntry> history() {
        return List.copyOf(history);
    }

    private void showHistory() {
        StringBuilder builder = new StringBuilder();
        for (HistoryEntry entry : history())
            builder.append(String.format("%.2f с — %s%n", entry.time(), entry.phase().label()));

        JTextArea area = new JTextArea(builder.toString(), 20, 35);
        area.setEditable(false);
        JOptionPane.showMessageDialog(
                this,
                new JScrollPane(area),
                "История состояний светофора №" + (index + 1),
                JOptionPane.INFORMATION_MESSAGE
        );
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (phase == null)
            return;

        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(
                RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON
        );

        boolean blink = (int) (time * 2) % 2 == 0;
        boolean red = phase == Phase.RED || phase == Phase.RED_YELLOW;
        boolean yellow = phase == Phase.YELLOW || phase == Phase.RED_YELLOW
                || (phase == Phase.OFF && blink);
        boolean green = phase == Phase.GREEN || (phase == Phase.FLASH_GREEN && blink);

        g2.setColor(new Color(20, 20, 20));
        g2.fillRoundRect(15, 25, 42, 105, 10, 10);

        drawLamp(g2, 22, 32, Color.RED, red);
        drawLamp(g2, 22, 64, Color.YELLOW, yellow);
        drawLamp(g2, 22, 96, Color.GREEN, green);

        g2.setColor(getForeground());
        g2.drawString(String.format("%.0f м", light.position()), 70, 40);
        g2.setFont(new Font("SansSerif", Font.BOLD, 22));
        g2.drawString(phase == Phase.OFF
                        ? "--"
                        : String.format("%.1f с", remaining),
                70, 75
        );
        g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
        g2.drawString(phase.label(), 65, 100);
        g2.dispose();
    }

    private void drawLamp(Graphics2D g, int x, int y, Color color, boolean enabled) {
        g.setColor(enabled ? color : new Color(60, 60, 60));
        g.fillOval(x, y, 28, 28);
    }
}
