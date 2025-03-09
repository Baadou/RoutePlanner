package fr.u_paris.gla.tuktuk.mvc;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class Controller {
    public static final String PATH_PROPERTY = "path";

    public Controller(View view, Model model) {
        model.addPropertyChangeListener(view);

        ExecutorService threadPool = Executors.newCachedThreadPool();

        view.onSubmit((start, end) ->
                      threadPool.execute(() -> model.updatePath(start, end)));
    }
}
