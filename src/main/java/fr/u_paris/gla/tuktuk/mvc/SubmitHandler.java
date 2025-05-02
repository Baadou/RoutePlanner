package fr.u_paris.gla.tuktuk.mvc;

@FunctionalInterface
public interface SubmitHandler {
    public void handleSubmit(String start, String end);
}
