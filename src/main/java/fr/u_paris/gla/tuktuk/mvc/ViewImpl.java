package fr.u_paris.gla.tuktuk.mvc;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.GridLayout;
import java.beans.PropertyChangeEvent;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.JTextField;
import javax.swing.border.Border;

import fr.u_paris.gla.tuktuk.idfm.StopEntry;

public final class ViewImpl implements View {
    private JFrame frame;

    private Container formPanel;
    private JTextField startInput;
    private JTextField endInput;
    private JButton submitButton;

    private Container pathPanel;
    private Component path;

    private Container loadingPanel;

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

        loadingPanel = new JPanel();
        loadingPanel.add(new JLabel("chargement"));
        setLoading(false);

        var rightPanel = new JPanel();
        rightPanel.add(pathPanel);
        rightPanel.add(loadingPanel);

        frame = new JFrame();
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        var framePane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, formPanel, rightPanel);
        framePane.setResizeWeight(0.5);
        frame.setContentPane(framePane);
        frame.setResizable(false);

        frame.pack();
        frame.setSize(640, 480);
        frame.setVisible(true);
    }

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        if (evt.getPropertyName().equals(Controller.PATH_PROPERTY)) {
            if (evt.getNewValue() instanceof Path p)
                setPath(p);
        } else if (evt.getPropertyName().equals(Controller.LOADING_PROPERTY)) {
            if (evt.getNewValue() instanceof Boolean p)
                setLoading(p);
        }

        frame.revalidate();
        frame.repaint();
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
            return;
        }

        for (StopEntry stop : path.stops()) {
            var label = new JLabel(stop.toString());
            label.setAlignmentX(JComponent.CENTER_ALIGNMENT);
            container.add(label);
        }
    }

    private void setLoading(boolean loading) {
        loadingPanel.setVisible(loading);
        pathPanel.setVisible(!loading);
    }
}
