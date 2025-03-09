package fr.u_paris.gla.tuktuk.mvc;

import java.awt.Component;
import java.awt.Container;
import java.beans.PropertyChangeEvent;

import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JSplitPane;
import javax.swing.JTextField;

import fr.u_paris.gla.tuktuk.idfm.StopEntry;

public final class ViewImpl implements View {
    private JFrame frame;

    private Container formPanel;
    private JTextField startInput;
    private JTextField endInput;
    private JButton submitButton;

    private Container pathPanel;
    private Component path;

    public ViewImpl() {
        formPanel = Box.createVerticalBox();

        startInput = new JTextField();
        formPanel.add(new JLabel("début"));
        formPanel.add(startInput);

        endInput = new JTextField();
        formPanel.add(new JLabel("fin"));
        formPanel.add(endInput);

        submitButton = new JButton("Y aller");
        formPanel.add(submitButton);

        pathPanel = Box.createVerticalBox();
        setPath(null);

        frame = new JFrame();
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        var framePane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, formPanel, pathPanel);
        framePane.setResizeWeight(0.5);
        frame.setContentPane(framePane);
        frame.setResizable(true);

        frame.pack();
        frame.setSize(640, 480);
        frame.setVisible(true);
    }

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        if (evt.getPropertyName().equals(Controller.PATH_PROPERTY)) {
            if (evt.getNewValue() instanceof Path p)
                setPath(p);
        }

        frame.revalidate();
        frame.repaint();
        frame.pack();
    }

    /**
     * Register a SubmitHandler to handle the submit action
     *
     * @param handler The SubmitHandler to be added
     */
    public void onSubmit(SubmitHandler handler) {
        submitButton.addActionListener(e -> {
            handler.handleSubmit(startInput.getText(), endInput.getText());
        });
    }

    private void setPath(Path path) {
        if (this.path != null) {
            pathPanel.remove(this.path);
        }

        var container = Box.createVerticalBox();
        pathPanel.add(container);
        this.path = container;

        if (path == null) {
            var label = new JLabel("/");
            label.setAlignmentX(JComponent.CENTER_ALIGNMENT);
            container.add(label);
            return;
        }

        for (StopEntry stop : path.stops()) {
            var label = new JLabel(stop.toString());
            label.setAlignmentX(JComponent.CENTER_ALIGNMENT);
            container.add(label);
        }
    }
}
