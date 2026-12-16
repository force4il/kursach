package track.ui;

import track.Controller;
import track.model.Model;

import javax.swing.*;
import java.awt.*;

public final class Events extends JFrame {

    private final JTextArea text = new JTextArea();
    private final JLabel stats = new JLabel("Событий: 0");
    private final Runnable unsubscribe;

    public Events(JFrame parent, Controller controller) {
        super("Журнал событий");

        setSize(850, 450);
        setLocationRelativeTo(parent);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        text.setEditable(false);
        text.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));

        JButton clear = new JButton("Очистить журнал");
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(clear, BorderLayout.NORTH);
        bottom.add(stats, BorderLayout.SOUTH);

        add(new JScrollPane(text), BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);

        unsubscribe = controller.subscribeEvents(event ->
                SwingUtilities.invokeLater(() -> refresh(controller))
        );

        refresh(controller);
        clear.addActionListener(e -> {
            controller.clearEvents();
            refresh(controller);
        });
    }

    private void refresh(Controller controller) {
        StringBuilder builder = new StringBuilder();
        int total = 0, violations = 0, phases = 0, others = 0;

        for (Model.Event event : controller.events()) {
            builder.append(event.format()).append("\n");
            total++;
            switch (event.type()) {
                case "Нарушение" -> violations++;
                case "Смена фазы" -> phases++;
                default -> others++;
            }
        }

        text.setText(builder.toString());
        text.setCaretPosition(text.getDocument().getLength());
        stats.setText(String.format(
                "Всего: %d  |  Нарушений: %d  |  Смен фаз: %d  |  Прочих: %d",
                total, violations, phases, others
        ));
    }

    @Override
    public void dispose() {
        unsubscribe.run();
        super.dispose();
    }
}
