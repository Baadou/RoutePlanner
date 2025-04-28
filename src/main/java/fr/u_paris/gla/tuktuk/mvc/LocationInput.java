package fr.u_paris.gla.tuktuk.mvc;

public sealed interface LocationInput {
    public record SuggestionInput(Suggestion suggestion) implements LocationInput {};
    public record UserInput(String value) implements LocationInput {};
}
