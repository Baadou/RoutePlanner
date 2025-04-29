package fr.u_paris.gla.tuktuk.mvc;

import java.awt.*;
import java.beans.PropertyChangeEvent;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import javax.swing.*;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;

import org.jxmapviewer.JXMapViewer;
import org.jxmapviewer.OSMTileFactoryInfo;
import org.jxmapviewer.viewer.DefaultTileFactory;
import org.jxmapviewer.viewer.DefaultWaypoint;
import org.jxmapviewer.viewer.TileFactoryInfo;
import org.jxmapviewer.viewer.Waypoint;
import org.jxmapviewer.viewer.WaypointPainter;
import org.jxmapviewer.input.PanMouseInputListener;
import org.jxmapviewer.input.ZoomMouseWheelListenerCursor;
import org.jxmapviewer.painter.CompoundPainter;
import org.jxmapviewer.viewer.GeoPosition;

import javax.swing.event.MouseInputListener;

import fr.u_paris.gla.tuktuk.idfm.StopEntry;
import fr.u_paris.gla.tuktuk.idfm.IDFMNetworkExtractor;
import fr.u_paris.gla.tuktuk.idfm.Itinerary.PathState;

public final class ViewImpl implements View {
    private JFrame frame;
    private JPanel menuPanel;
    private CompletableTextField startInput;
    private CompletableTextField endInput;
    private JButton submitButton;
    private JButton load;
    
    

    private Container loadingPanel;
    private Container path;

    private JLabel travelTimeLabel;

    private JXMapViewer mapViewer; // map

    /**
     * Displays the app's UI
     */
    public ViewImpl() {
        frame = new JFrame("Itinéraire");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        Dimension screenSize = Toolkit.getDefaultToolkit().getScreenSize();
        int width = (int) (screenSize.width * 0.7), height = (int) (screenSize.height * 0.7);
        frame.setSize(width, height);
        frame.setLocationRelativeTo(null);
        frame.setLayout(new BorderLayout());

        // Menu gauche
        menuPanel = new JPanel();
        menuPanel.setLayout(new BorderLayout());
        menuPanel.setPreferredSize(new Dimension(260, frame.getHeight()));
        menuPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Recherche
        JPanel searchPanel = new JPanel();
        searchPanel.setLayout(new GridLayout(3, 1, 5, 5));

        startInput = new CompletableTextField();
        startInput.setColumns(20);
        startInput.setText("Recherche / Départ");
        startInput.setForeground(Color.GRAY);
        startInput.addFocusListener(new FocusListener() {
            @Override
            public void focusGained(FocusEvent e) {
                if (startInput.getText().equals("Recherche / Départ")) {
                    startInput.setText("");
                    startInput.setForeground(Color.BLACK);
                }
            }

            @Override
            public void focusLost(FocusEvent e) {
                if (startInput.getText().isEmpty()) {
                    startInput.setText("Recherche / Départ");
                    startInput.setForeground(Color.GRAY);
                }
            }
        });

        endInput = new CompletableTextField();
        endInput.setColumns(20);
        endInput.setText("Destination");
        endInput.setForeground(Color.GRAY);
        endInput.addFocusListener(new FocusListener() {
            @Override
            public void focusGained(FocusEvent e) {
                if (endInput.getText().equals("Destination")) {
                    endInput.setText("");
                    endInput.setForeground(Color.BLACK);
                }
            }

            @Override
            public void focusLost(FocusEvent e) {
                if (endInput.getText().isEmpty()) {
                    endInput.setText("Destination");
                    endInput.setForeground(Color.GRAY);
                }
            }
        });

        submitButton = new JButton("Y aller");

        searchPanel.add(startInput);
        searchPanel.add(endInput);
        //searchPanel.add(submitButton);
        frame.add(menuPanel, BorderLayout.WEST);

        path = new JPanel();
        path.setLayout(new BoxLayout(path, BoxLayout.Y_AXIS));
        menuPanel.add(path, BorderLayout.SOUTH);

        // Pour afficher le temps de trajet
        JPanel travelTimePanel = new JPanel();
        travelTimePanel.setLayout(new BoxLayout(travelTimePanel, BoxLayout.X_AXIS));

        // Label constant
        JLabel travelTimeConstantLabel = new JLabel("Temps de trajet : ");
        travelTimeConstantLabel.setAlignmentX(JComponent.LEFT_ALIGNMENT);
        travelTimePanel.add(travelTimeConstantLabel);

        // Label dynamique
        travelTimeLabel = new JLabel(""); // Valeur par défaut
        travelTimeLabel.setAlignmentX(JComponent.LEFT_ALIGNMENT);
        travelTimePanel.add(travelTimeLabel);

        // Ajouter le panneau au menuPanel
        menuPanel.add(travelTimePanel, BorderLayout.SOUTH);

        loadingPanel = new JPanel();
        loadingPanel.add(new JLabel("chargement"));
        setLoading(false);

        // Resultat
        // itineraryDisplay = new JTextArea();
        // itineraryDisplay.setEditable(false);
        // itineraryDisplay.setLineWrap(true);
        // itineraryDisplay.setWrapStyleWord(true);

        JScrollPane itineraryScroll = new JScrollPane(path);

        menuPanel.add(searchPanel, BorderLayout.NORTH);
        menuPanel.add(loadingPanel, BorderLayout.CENTER);
        menuPanel.add(itineraryScroll, BorderLayout.CENTER);

        // Configuration de la map
        mapViewer = new JXMapViewer();
        TileFactoryInfo info = new OSMTileFactoryInfo();
        DefaultTileFactory tileFactory = new DefaultTileFactory(info);
        mapViewer.setTileFactory(tileFactory);

        // Position de départ (zoom)
        mapViewer.setZoom(4);
        mapViewer.setAddressLocation(new GeoPosition(48.8566, 2.35223));

        // Controle avec la souris
        MouseInputListener mia = new PanMouseInputListener(mapViewer);
        mapViewer.addMouseListener(mia);
        mapViewer.addMouseMotionListener(mia);
        mapViewer.addMouseWheelListener(new ZoomMouseWheelListenerCursor(mapViewer));
        
        
        JButton clean=new JButton("clean");
        clean.addActionListener(e->{
        	startInput.setText("");
        	endInput.setText("");
        	resetMap();
        	path.removeAll();
        	path.repaint();
        	travelTimeLabel.setText("");
        });
        
        JPanel panelButton=new JPanel();
        panelButton.add(submitButton);
        panelButton.add(clean);
        searchPanel.add(panelButton);
        load=new JButton("Mise à jour");
        
        // Ajout des composants dans la fenêtre
        frame.add(menuPanel, BorderLayout.WEST);
        frame.add(mapViewer, BorderLayout.CENTER);
        frame.add(load,BorderLayout.SOUTH);
        frame.setVisible(true);
        frame.requestFocusInWindow();
    }

    @SuppressWarnings("unchecked")
    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        if (evt.getPropertyName().equals(Controller.PATH_PROPERTY)) {
            if (evt.getNewValue() instanceof List<?> l) {
                List<PathState> path = (List<PathState>) l;
                setPath(path);
                drawPath(path);
            }
        } else if (evt.getPropertyName().equals(Controller.LOADING_PROPERTY)) {
            if (evt.getNewValue() instanceof Boolean p)
                setLoading(p);
        } else if (evt.getPropertyName().equals(Controller.START_COMPLETIONS_PROPERTY)) {
            if (evt.getNewValue() instanceof List<?> l)
                setStartCompletions((List<Suggestion>) l);
        } else if (evt.getPropertyName().equals(Controller.END_COMPLETIONS_PROPERTY)) {
            if (evt.getNewValue() instanceof List<?> l)
                setEndCompletions((List<Suggestion>) l);
        } else if (evt.getPropertyName().equals(Controller.TRAVEL_TIME_PROPERTY)) {
            String travelTime = (String) evt.getNewValue();
            travelTimeLabel.setText(travelTime);
        } else {
            System.err.printf("unknown Event: %s: %s\n", evt.getPropertyName(), evt.getNewValue());
        }

    }

    @Override
    public void onSubmit(SubmitHandler handler) {
        ActionListener al = e -> handler.handleSubmit(startInput.getText(), endInput.getText());

        submitButton.addActionListener(al);
        startInput.addActionListener(al);
        endInput.addActionListener(al);
    }

    public void onEditStart(Consumer<String> handler) {
        startInput.onModified(handler);
    }

    public void onEditEnd(Consumer<String> handler) {
        endInput.onModified(handler);
    }

    private void setPath(List<PathState> path) {
        this.path.removeAll();

        var container = Box.createVerticalBox();
        this.path.add(container);

        if (path == null) {
            return;
        }

        for (PathState stopState : path) {
            StopEntry stop = stopState.stop;
            var label = new JLabel(stop.toString());
            label.setAlignmentX(JComponent.CENTER_ALIGNMENT);
            container.add(label);
        }
    }

    private void setLoading(boolean loading) {
        loadingPanel.setVisible(!loading);
        path.setVisible(!loading);
    }

    private void setStartCompletions(List<Suggestion> completions) {
        setCompletions(completions, startInput);
    }

    private void setEndCompletions(List<Suggestion> completions) {
        setCompletions(completions, endInput);
    }

    private void setCompletions(List<Suggestion> completions, CompletableTextField input) {
        if (completions == null) {
            completions = List.of();
        }

        input.setCompletions(completions);
    }

    /**
     * Draws a path on the map
     * 
     * @param path The path to draw
     */
    @SuppressWarnings("unchecked")
    private void drawPath(List<PathState> path) {
        if (path == null || path.isEmpty())
            return;

        List<GeoPosition> routePoints = new ArrayList<>();
        Set<Waypoint> waypoints = new HashSet<>();

        for (PathState stopState : path) {
            StopEntry stop = stopState.stop;
            routePoints.add(new GeoPosition(stop.latitude, stop.longitude));
        }

        // Ajout des waypoints de départ et de destination
        StopEntry start = path.get(0).stop;
        StopEntry end = path.get(path.size() - 1).stop;
        GeoPosition startpos = new GeoPosition(start.latitude,start.longitude); 
        GeoPosition endpos=new GeoPosition(end.latitude,end.longitude);
        mapViewer.zoomToBestFit(new HashSet(List.of(startpos,endpos)), 0.7);
        
        waypoints.add(new DefaultWaypoint(new GeoPosition(start.latitude, start.longitude)));
        waypoints.add(new DefaultWaypoint(new GeoPosition(end.latitude, end.longitude)));

        // Création du painter pour le tracé
        PathDrawing routePainter = new PathDrawing(routePoints);

        // Création du painter pour les waypoints
        WaypointPainter<Waypoint> waypointPainter = new WaypointPainter<>();
        waypointPainter.setWaypoints(waypoints);

        // Superposition des deux painters
        CompoundPainter<JXMapViewer> compoundPainter = new CompoundPainter<>();
        compoundPainter.setPainters(routePainter, waypointPainter);
        mapViewer.setOverlayPainter(compoundPainter);

        mapViewer.repaint();
    }
    
    public void resetMap() {
        GeoPosition defaultPosition = new GeoPosition(48.8566, 2.3522); // Paris
        mapViewer.setZoom(4);
        mapViewer.setAddressLocation(defaultPosition);
        
        // Supprimer les marqueurs
        WaypointPainter<Waypoint> painter = new WaypointPainter<>();
        painter.setWaypoints(new HashSet<>());
        mapViewer.setOverlayPainter(painter);
        mapViewer.repaint();
    }

    public static  interface UpdateHandler {
    	void handleUpdate();
    	
    }
	@Override
	public void onUpdateNetWork(UpdateHandler handler) {
		load.addActionListener(
				e->{
					JDialog dialog = new JDialog(frame, "Chargement", true); // true = modale
			        JLabel label = new JLabel("Chargement en cours...");
			        dialog.add(label);
			        dialog.setSize(200, 100);
			        dialog.setLocationRelativeTo(frame);

			        // Crée une tâche de fond
			        SwingWorker<Void, Void> worker = new SwingWorker<>() {
			            @Override
			            protected Void doInBackground() throws Exception {
			                IDFMNetworkExtractor.extractIDFM("src/main/resources/fr/u_paris/gla/tuktuk/stations.txt");
			                handler.handleUpdate();
			                return null;
			            }

			            @Override
			            protected void done() {
			                dialog.dispose();
			            }
			        };

			        worker.execute();      // lance la tâche
			        dialog.setVisible(true); // bloque la fenêtre principale pendant le chargement
					
				});
	}

	
    
   

}
