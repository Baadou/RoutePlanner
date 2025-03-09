package fr.u_paris.gla.tuktuk.mvc;

import java.beans.PropertyChangeListener;

public interface View extends PropertyChangeListener {
    public void onSubmit(SubmitHandler handler);
}
