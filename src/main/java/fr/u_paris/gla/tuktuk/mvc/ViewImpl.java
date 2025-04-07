package fr.u_paris.gla.tuktuk.mvc;

import java.awt.Container;
import java.awt.event.ActionListener;
import java.beans.PropertyChangeEvent;
import java.util.List;
import java.util.function.Consumer;

import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSplitPane;

import fr.u_paris.gla.tuktuk.idfm.StopEntry;

public final class ViewImpl implements View {
    private JFrame frame;

    private Container formPanel;
    private CompletableTextField startInput;
    private CompletableTextField endInput;
    private JButton submitButton;

    private Container path;
    private Container loadingPanel;

    public ViewImpl() {
        formPanel = Box.createVerticalBox();

        startInput = new CompletableTextField();
        formPanel.add(new JLabel("début"));
        formPanel.add(startInput);

        endInput = new CompletableTextField();
        formPanel.add(new JLabel("fin"));
        formPanel.add(endInput);

        submitButton = new JButton("Y aller");
        formPanel.add(submitButton);

        path = Box.createVerticalBox();
        setPath(null);

        loadingPanel = new JPanel();
        loadingPanel.add(new JLabel("chargement"));
        setLoading(false);

        var rightPanel = new JPanel();
        rightPanel.add(path);
        rightPanel.add(loadingPanel);
        rightPanel.setPreferredSize(formPanel.getPreferredSize());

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
    @SuppressWarnings("unchecked")
    public void propertyChange(PropertyChangeEvent evt) {
        if (evt.getPropertyName().equals(Controller.PATH_PROPERTY)) {
            if (evt.getNewValue() instanceof List<?> l)
                setPath((List<StopEntry>) l);
        } else if (evt.getPropertyName().equals(Controller.LOADING_PROPERTY)) {
            if (evt.getNewValue() instanceof Boolean p)
                setLoading(p);
        } else if (evt.getPropertyName().equals(Controller.START_COMPLETIONS_PROPERTY)) {
            if (evt.getNewValue() instanceof List<?> l)
                setStartCompletions((List<Suggestion>) l);
        } else if (evt.getPropertyName().equals(Controller.END_COMPLETIONS_PROPERTY)) {
            if (evt.getNewValue() instanceof List<?> l)
                setEndCompletions((List<Suggestion>) l);
        } else {
            System.err.printf("unknown Event: %s: %s\n", evt.getPropertyName(), evt.getNewValue());
        }

        frame.revalidate();
        frame.repaint();
    }

    @Override
    public void onSubmit(SubmitHandler handler) {
        ActionListener al = e -> handler.handleSubmit(startInput.getText(), endInput.getText());

        submitButton.addActionListener(al);
        startInput.addActionListener(al);
        endInput.addActionListener(al);
    }

    @Override
    public void onEditStart(Consumer<String> handler) {
        startInput.onModified(handler);
    }

    @Override
    public void onEditEnd(Consumer<String> handler) {
        endInput.onModified(handler);
    }

    private void setPath(List<StopEntry> path) {
        this.path.removeAll();

        var container = Box.createVerticalBox();
        this.path.add(container);

        if (path == null) {
            return;
        }

        for (StopEntry stop : path) {
            var label = new JLabel(stop.toString());
            label.setAlignmentX(JComponent.CENTER_ALIGNMENT);
            container.add(label);
        }
    }

    private void setLoading(boolean loading) {
        loadingPanel.setVisible(loading);
        path.setVisible(!loading);
    }

    private void setStartCompletions(List<Suggestion> completions) {
        setCompletions(completions, startInput);
    }

    private void setEndCompletions(List<Suggestion> completions) {
        setCompletions(completions, endInput);
    }

    private void setCompletions(List<Suggestion> completions, CompletableTextField input) {
        if (completions == null) {
            completions = List.of();
        }

        input.setCompletions(completions);
    }
}

