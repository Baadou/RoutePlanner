package fr.u_paris.gla.tuktuk.mvc;

import java.beans.PropertyChangeListener;

/** An application view following the MVC pattern */
public interface View extends PropertyChangeListener {
    public void onSubmit(SubmitHandler handler);
}
