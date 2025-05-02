package fr.u_paris.gla.tuktuk.mvc;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** An application controller following the MVC pattern */
public final class Controller {
    public static final String PATH_PROPERTY = "path";
    public static final String LOADING_PROPERTY = "loading";
    public static final String START_COMPLETIONS_PROPERTY = "startCompletions";
    public static final String END_COMPLETIONS_PROPERTY = "endCompletions";
    public static final String TRAVEL_TIME_PROPERTY = "travelTime";
    private Model model;

    public Controller(View view, Model model) {
    	this.model=model;
        model.addPropertyChangeListener(view);

        // to avoid freezing the UI while performing long
        // calculations, all model methods are called on a
        // separate thread
        ExecutorService threadPool = Executors.newCachedThreadPool();

        view.onSubmit((start, end) -> threadPool.execute(() -> model.updatePath(start, end)));
        view.onEditStart(startInput -> threadPool.execute(() -> model.updateStartInput(startInput)));
        view.onEditEnd(endInput -> threadPool.execute(() -> model.updateEndInput(endInput)));
        view.onUpdateNetWork(()->threadPool.execute(()->model.updatestationMap()));
    }
    
    
    
}
