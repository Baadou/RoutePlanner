package fr.u_paris.gla.tuktuk.mvc;

import java.beans.PropertyChangeListener;
import java.util.function.Consumer;

import javax.swing.JTextArea;

/** An application view following the MVC pattern */
public interface View extends PropertyChangeListener {
    /**
     * Register a SubmitHandler to handle the submit action
     *
     * @param handler The SubmitHandler to be registered
     */
    public void onSubmit(SubmitHandler handler);

    /**
     * Register a callback for when the start input is edited
     *
     * @param handler the callback to be registered
     */
    public void onEditStart(Consumer<String> handler);

    /**
     * Register a callback for when the end input is edited
     *
     * @param handler the callback to be registered
     */
    public void onEditEnd(Consumer<String> handler);

}
