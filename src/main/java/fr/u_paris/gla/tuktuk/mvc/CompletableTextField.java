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
import javax.swing.JTextField;
import javax.swing.JWindow;
import javax.swing.event.AncestorEvent;
import javax.swing.event.AncestorListener;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import fr.u_paris.gla.tuktuk.idfm.StopEntry;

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

    public void setCompletions(List<StopEntry> completions) {
        var textfield = this;

        var container = popup.getContentPane();
        container.removeAll();

        for (StopEntry completion : completions) {
            var label = new JLabel(completion.lname);
            label.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    textfield.setText(completion.lname);
                }
            });
            container.add(label);
        }

        popup.setSize(popup.getWidth(), popup.getMinimumSize().height);

        container.setVisible(false);
        container.setVisible(true);
    }

    public void onModified(Consumer<String> callback) {
        var textfield = this;
        this.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                callback.accept(textfield.getText());
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                callback.accept(textfield.getText());
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                callback.accept(textfield.getText());
            }
        });
    }
}
