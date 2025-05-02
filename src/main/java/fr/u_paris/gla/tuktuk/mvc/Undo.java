package fr.u_paris.gla.tuktuk.mvc;

import java.util.List;
import java.util.function.Consumer;

import javax.swing.undo.AbstractUndoableEdit;
import javax.swing.undo.UndoManager;
import javax.swing.undo.UndoableEdit;

public class Undo {
	
	private static class UndoableModification extends AbstractUndoableEdit {
		private List<Suggestion> suggestions;
		private Consumer<List<Suggestion>> setSuggestion;
		
		public UndoableModification(List<Suggestion> list,Consumer<List<Suggestion>> action) {
			this.suggestions=list;
			this.setSuggestion=action;
		}
		
		public boolean canUndo() {
			return true;
		}
		public boolean canRedo() {
			return false;
		}
		public void undo() {
			setSuggestion.accept(suggestions);
		}
		
		
		public String getPresentationName() {
			return "";
		}
		
	}
	
	private static class Manager extends UndoManager{
		
		public boolean addEdit(UndoableEdit edit) {
			return super.addEdit(edit);
		}
		
		public void undo() {
			super.undo();
		}
		
	}
	
	

}
