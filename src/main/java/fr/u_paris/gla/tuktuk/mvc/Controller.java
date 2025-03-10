package fr.u_paris.gla.tuktuk.mvc;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** An application controller following the MVC pattern */
public final class Controller {
    public static final String PATH_PROPERTY = "path";
    public static final String LOADING_PROPERTY = "loading";

    public Controller(View view, Model model) {
        model.addPropertyChangeListener(view);

        // to avoid freezing the UI while performing long
        // calculations, all model methods are called on a
        // separate thread
        ExecutorService threadPool = Executors.newCachedThreadPool();

        view.onSubmit((start, end) -> threadPool.execute(() -> model.updatePath(start, end)));
    }
}
