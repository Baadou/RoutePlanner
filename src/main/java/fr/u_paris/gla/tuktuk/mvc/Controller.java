package fr.u_paris.gla.tuktuk.mvc;

/** An application controller following the MVC pattern */
public final class Controller {
    public static final String PATHS_PROPERTY = "paths";
    public static final String LOADING_PROPERTY = "loading";
    public static final String START_COMPLETIONS_PROPERTY = "startCompletions";
    public static final String END_COMPLETIONS_PROPERTY = "endCompletions";
    public static final String TRAVEL_TIME_PROPERTY = "travelTime";

    public Controller(View view, Model model) {
        model.addPropertyChangeListener(view);

        view.onSubmit((start, end) -> model.updatePath(start, end));
        view.onEditStart(startInput -> model.updateStartInput(startInput));
        view.onEditEnd(endInput -> model.updateEndInput(endInput));
    }
}
