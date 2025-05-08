package fr.u_paris.gla.tuktuk.mvc;

import java.awt.Dimension;
import java.awt.Window.Type;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.function.Consumer;

import javax.swing.Box;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.JWindow;
import javax.swing.event.AncestorEvent;
import javax.swing.event.AncestorListener;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;


final class CompletableTextField extends JTextField {
    private JWindow popup;

    CompletableTextField() {
        super(50);

        this.setMaximumSize(this.getPreferredSize());

        popup = new JWindow();
        popup.setType(Type.POPUP);
        popup.setAlwaysOnTop(false);
        var box = Box.createVerticalBox();
        box.setAlignmentY(Box.TOP_ALIGNMENT);
        popup.setContentPane(box);

        var textfield = this;

        addAncestorListener(new AncestorListener() {
            // we don't care about those
            @Override public void ancestorAdded(AncestorEvent event) {}
            @Override public void ancestorRemoved(AncestorEvent event) {}

            @Override
            public void ancestorMoved(AncestorEvent event) {
                var location = getLocationOnScreen();
                location.y += getHeight();
                popup.setLocation(location);
            }
        });

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                popup.setSize(new Dimension(textfield.getWidth(), popup.getHeight()));
            }
        });

        addFocusListener(new FocusListener() {
            @Override
            public void focusGained(FocusEvent e) {
                popup.setVisible(true);
            }

            @Override
            public void focusLost(FocusEvent e) {
                popup.setVisible(false);
            }
        });
    }

    public void setCompletions(List<Suggestion> completions) {
        var textfield = this;
        var container = popup.getContentPane();
        container.removeAll();
    
        for (Suggestion completion : completions) {
            var panel = new JPanel(new java.awt.BorderLayout());

            String lineCompletion = completion.label;
            if (completion.type == Suggestion.Type.STATION && completion.nameLine != null && completion.transportType != null) {
                lineCompletion += String.format(" | %s %s", completion.transportType.toUpperCase(), completion.nameLine);
            }
            var label = new JLabel(lineCompletion);
            panel.add(label, java.awt.BorderLayout.CENTER);


            //var panel = new JPanel(); // for the line
            //panel.setLayout(new java.awt.BorderLayout());
            //var label = new JLabel(completion.label);
            //panel.add(label, java.awt.BorderLayout.CENTER);

            // Montre l'adresse entière
            panel.setToolTipText(completion.label);

            panel.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (completion.nameLine != null) {
                        textfield.setText(completion.label + " | " + completion.nameLine);
                    } else {
                        textfield.setText(completion.label);
                    }
                    popup.setVisible(false);
                }
    
                @Override
                public void mouseEntered(MouseEvent e) {
                    panel.setBackground(new java.awt.Color(220, 220, 220));
                }
    
                @Override
                public void mouseExited(MouseEvent e) {
                    panel.setBackground(null);
                }
            });
    
            container.add(panel);
        }
    
        popup.setSize(textfield.getWidth(), popup.getMinimumSize().height);
        container.setVisible(false);
        container.setVisible(true);
    }
        

    public void onModified(Consumer<String> callback) {
        var textfield = this;
        this.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                handleTextChange();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                handleTextChange();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                handleTextChange();
            }

            private void handleTextChange() {
                String text = textfield.getText();
                callback.accept(text);
    
                // If zone empty don't show else show the panel again (re appear when modify the text)
                if (text.isEmpty()) {
                    popup.setVisible(false);
                } else {
                    popup.setVisible(true);
                }
            }
        });
    }
}
