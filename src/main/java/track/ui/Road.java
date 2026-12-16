package track.ui;

import javax.swing.*;
import java.awt.*;

import track.model.TrafficLight;
import track.model.TrafficLight.Phase;
import track.model.Model;

public final class Road extends JPanel {

    private Model.State state;

    public Road() {
        setBackground(new Color(24, 35, 45));
        setPreferredSize(new Dimension(900, 350));
    }

    public void setState(Model.State state) {
        this.state = state;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        if (state == null)
            return;

        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int width = getWidth();
        int height = getHeight();

        int roadY = height / 2 - 50;
        int roadHeight = 100;

        double origin = Math.max(0, state.x() - 100);
        double scale = Math.max(1, width - 80) / 700.0;

        drawRoad(g2, width, roadY, roadHeight, origin, scale);
        for (TrafficLight light : state.lights()) {
            int lightX = 40 + (int) ((light.position() - origin) * scale);
            if (lightX < -40 || lightX > width + 40)
                continue;

            drawLight(g2, light, lightX, roadY, roadHeight);
        }

        int carX = 40 + (int) ((state.x() - origin) * scale);
        int carY = roadY + roadHeight / 2 - 20;

        drawCar(g2, carX, carY);
        g2.dispose();
    }

    private void drawRoad(Graphics2D g, int width, int y, int height, double origin, double scale) {
        g.setColor(new Color(65, 68, 75));
        g.fillRect(0, y, width, height);
        g.setColor(Color.WHITE);
        g.fillRect(0, y, width, 3);
        g.fillRect(0, y + height - 3, width, 3);
        g.setColor(new Color(235, 210, 80));

        int offset = (int) (origin * scale) % 50;
        for (int i = -offset; i < width; i += 50)
            g.fillRect(i, y + height / 2, 25, 3);
    }

    private void drawLight(Graphics2D g, TrafficLight light, int x, int roadY, int roadHeight) {
        g.setColor(Color.GRAY);
        g.fillRect(x - 2, roadY - 80, 4, 80);
        g.setColor(new Color(20, 20, 20));
        g.fillRoundRect(x - 13, roadY - 110, 26, 60, 8, 8);

        Phase phase = light.phase(state.time());

        boolean blink = (int) (state.time() * 2) % 2 == 0;
        boolean red = phase == Phase.RED || phase == Phase.RED_YELLOW;
        boolean yellow = phase == Phase.YELLOW
                || phase == Phase.RED_YELLOW
                || (phase == Phase.OFF && blink);
        boolean green = phase == Phase.GREEN || (phase == Phase.FLASH_GREEN && blink);

        drawLamp(g, x - 7, roadY - 105, Color.RED, red);
        drawLamp(g, x - 7, roadY - 87, Color.YELLOW, yellow);
        drawLamp(g, x - 7, roadY - 69, Color.GREEN, green);

        g.setColor(Color.WHITE);
        g.drawLine(x, roadY, x, roadY + roadHeight);
        g.drawString(String.format("%.0f м", light.position()), x - 15, roadY - 120);
    }

    private void drawLamp(Graphics2D g, int x, int y, Color color, boolean enabled) {
        g.setColor(enabled ? color : new Color(65, 65, 65));
        g.fillOval(x, y, 14, 14);
    }

    private void drawCar(Graphics2D g, int x, int y) {

        g.setColor(new Color(65, 130, 230));
        g.fillRoundRect(x - 35, y - 15, 70, 30, 12, 12);

        g.setColor(new Color(35, 70, 120));
        g.fillRoundRect(x - 20, y - 23, 40, 15, 8, 8);

        g.setColor(new Color(150, 200, 240));
        g.fillRect(x - 15, y - 20, 12, 9);
        g.fillRect(x + 3, y - 20, 12, 9);

        g.setColor(Color.BLACK);
        g.fillOval(x - 22, y + 8, 14, 14);
        g.fillOval(x + 8, y + 8, 14, 14);

        g.setColor(Color.YELLOW);
        g.fillOval(x + 28, y - 6, 6, 8);
    }
}
