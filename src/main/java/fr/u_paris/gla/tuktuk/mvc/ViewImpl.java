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
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import org.jxmapviewer.JXMapViewer;
import org.jxmapviewer.OSMTileFactoryInfo;
import org.jxmapviewer.viewer.DefaultTileFactory;
import org.jxmapviewer.viewer.DefaultWaypoint;
import org.jxmapviewer.viewer.TileFactoryInfo;
import org.jxmapviewer.viewer.Waypoint;
import org.jxmapviewer.viewer.WaypointPainter;
import org.jxmapviewer.input.PanMouseInputListener;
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
    private CompoundPainter<JXMapViewer> compoundPainter;

    private JLabel travelTimeLabel;
    private JPanel lastSelected;

    private JXMapViewer mapViewer; // map
    private boolean isZooming = false;
    private boolean pathFinded = false;
    private GeoPosition start = new GeoPosition(48.8566, 2.35223); // Paris
    private Set<GeoPosition> target = new HashSet<>();

    /**
     * Displays the app's UI
     */
    public ViewImpl() {
        try {
            UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel");
        } catch (Exception e) {
            e.printStackTrace();
        }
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
        // menuPanel.setPreferredSize(new Dimension(260, frame.getHeight()));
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

        path = new JPanel();
        path.setLayout(new BoxLayout(path, BoxLayout.Y_AXIS));
        menuPanel.add(path, BorderLayout.SOUTH);

        loadingPanel = new JPanel();
        loadingPanel.add(new JLabel("chargement"));
        setLoading(false);

        travelTimeLabel = new JLabel("");
        travelTimeLabel.setAlignmentX(JComponent.LEFT_ALIGNMENT);

        // Resultat
        // itineraryDisplay = new JTextArea();
        // itineraryDisplay.setEditable(false);
        // itineraryDisplay.setLineWrap(true);
        // itineraryDisplay.setWrapStyleWord(true);

        JScrollPane itineraryScroll = new JScrollPane(path);

        // Augmenter la sensibilité de la barre de défilement
        itineraryScroll.addMouseWheelListener(e -> {
            int scollValue = e.getUnitsToScroll();
            JScrollBar scrollMult = itineraryScroll.getVerticalScrollBar();
            scrollMult.setValue(scrollMult.getValue() + (scollValue * 20));
        });

        menuPanel.add(searchPanel, BorderLayout.NORTH);
        menuPanel.add(loadingPanel, BorderLayout.CENTER);
        menuPanel.add(itineraryScroll, BorderLayout.CENTER);

        // Configuration de la map
        mapViewer = new JXMapViewer();
        TileFactoryInfo info = new OSMTileFactoryInfo();
        DefaultTileFactory tileFactory = new DefaultTileFactory(info);
        mapViewer.setTileFactory(tileFactory);

        // Position de départ (zoom)
        mapViewer.setZoom(7);
        mapViewer.setAddressLocation(start);

   

        MouseInputListener mouse = new PanMouseInputListener(mapViewer);
        mapViewer.addMouseListener(mouse);
        mapViewer.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    int currentZoom = mapViewer.getZoom();
                    Point mousePoint = e.getPoint();
                    GeoPosition positionNow = mapViewer.convertPointToGeoPosition(mousePoint);
                    int targetZoom;
        
                    if (SwingUtilities.isLeftMouseButton(e)) {
                        targetZoom = Math.max(0, currentZoom - 1);
                    } else if (SwingUtilities.isRightMouseButton(e)) {
                        targetZoom = Math.min(18, currentZoom + 1);
                    } else {
                        return;
                    }
                    slowZoom(targetZoom, mousePoint, positionNow);
                }
            }
        });
        mapViewer.addMouseMotionListener(mouse);
        mapViewer.addMouseWheelListener(e -> {
            if (isZooming) {
                return;
            }
            isZooming = true;
            int roll = e.getWheelRotation();
            int currentZoom = mapViewer.getZoom();
            int targetZoom = Math.max(0, Math.min(currentZoom - roll, 18));
            Point mousePoint = e.getPoint();
            GeoPosition positionNow = mapViewer.convertPointToGeoPosition(mousePoint);
            slowZoom(targetZoom, mousePoint, positionNow);
            Timer timer = new Timer(100, evt -> isZooming = false);
            timer.setRepeats(false);
            timer.start();
        });

        // Boutons zoom in / zoom out / recenter
        JPanel zoomPanel = new JPanel();
        zoomPanel.setLayout(new BoxLayout(zoomPanel, BoxLayout.Y_AXIS)); // position verticale
        zoomPanel.setOpaque(false); // transparent to not hide a part of the map

        JButton zoomInButton = new JButton("+");
        JButton zoomOutButton = new JButton("-");
        JButton recenterButton = new JButton("Recentrer");

        zoomInButton.addActionListener(e -> {
            int zoom = mapViewer.getZoom();
            mapViewer.setZoom(Math.max(zoom - 1, 0));
        });

        zoomOutButton.addActionListener(e -> {
            int zoom = mapViewer.getZoom();
            mapViewer.setZoom(Math.min(zoom + 1, 20));
        });

        recenterButton.addActionListener(e -> {
            mapViewer.setZoom(7);
            if (pathFinded) {
                if (target.size() >= 2) {
                    mapViewer.zoomToBestFit(target, 0.7);
                } else if (target.size() == 1){
                    mapViewer.setAddressLocation(target.iterator().next());
                } else {
                    mapViewer.setAddressLocation(start);
                    mapViewer.setCenterPosition(start); 
                }
            } else {
                mapViewer.setAddressLocation(start);
                mapViewer.setCenterPosition(start);
            }
        });

        // Add to the panel
        zoomPanel.add(zoomInButton);
        zoomPanel.add(zoomOutButton);
        zoomPanel.add(recenterButton);

        // Add le panel zoom to the right panel (map)
        mapViewer.setLayout(new BorderLayout());
        mapViewer.add(zoomPanel, BorderLayout.EAST); // top right corner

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
        frame.add(load,BorderLayout.SOUTH);
        

        // Ajout des composants dans la fenêtre

        // too general, not precise enough
        // frame.add(menuPanel, BorderLayout.WEST);
        // frame.add(mapViewer, BorderLayout.CENTER);

        // To configure the split pane
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);

        // MenuPanel on the left
        splitPane.setLeftComponent(menuPanel);

        // MenuPanel on the right
        splitPane.setRightComponent(mapViewer);

        // Separator
        splitPane.setDividerLocation(340); // Largeur menuPanel

        // Redimensionnement
        splitPane.setResizeWeight(0.2); // 20% menu, 80% carte

        // Add splitPane to the frame
        frame.add(splitPane, BorderLayout.CENTER);
        frame.setVisible(true);
        frame.requestFocusInWindow();
    }

    @SuppressWarnings("unchecked")
    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        if (evt.getPropertyName().equals(Controller.PATH_PROPERTY)) {
            if (evt.getNewValue() instanceof List<?> l) {
                List<List<PathState>> path = (List<List<PathState>>) l;
                displayAllPaths(path);
                if (!path.isEmpty()) {
                    drawPath(path.get(0));// affichage du trajet le plus court sur la map
                    pathFinded = true;
                } else {
                    pathFinded = false;
                    clearPath();
                }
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

    private void highlightSelectedOption(JPanel selected) {
        if (lastSelected != null) {
            lastSelected.setBackground(Color.WHITE);
        }
        selected.setBackground(new Color(220, 235, 255));
        lastSelected = selected;
    }

    private void displayAllPaths(List<List<PathState>> allPaths) {
        path.removeAll();
        var mainBox = Box.createVerticalBox();

        for (int i = 0; i < allPaths.size(); i++) {
            List<PathState> route = allPaths.get(i);

            JPanel optionPanel = new JPanel();
            optionPanel.setLayout(new BoxLayout(optionPanel, BoxLayout.Y_AXIS));
            optionPanel.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(Color.LIGHT_GRAY),
                    BorderFactory.createEmptyBorder(5, 5, 5, 5)));
            optionPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
            optionPanel.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            optionPanel.setOpaque(true);
            optionPanel.setBackground(Color.WHITE);

            // 1) Titre avec temps total
            PathState lastState = route.get(route.size() - 1);
            int totalSec = lastState.getTotalTime();
            int min = totalSec / 60, sec = totalSec % 60;
            JLabel title = new JLabel(String.format("Option %d : %d min %d s", i + 1, min, sec));
            title.setAlignmentX(Component.LEFT_ALIGNMENT);
            title.setFont(title.getFont().deriveFont(Font.BOLD));
            optionPanel.add(title);

            // 2) Liste des arrêts
            String currentLine = null;
            String currentType = null;

            for (int j = 0; j < route.size(); j++) {
                PathState ps = route.get(j);

                // Au premier arrêt ou lors d'un changement de ligne
                if (currentLine == null || !currentLine.equals(ps.transport.line)) {
                    currentLine = ps.transport.line;
                    currentType = ps.transport.type;

                    JLabel lineLabel = new JLabel(currentType.toUpperCase() + " " + currentLine + " :");
                    lineLabel.setFont(lineLabel.getFont().deriveFont(Font.BOLD));
                    lineLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
                    lineLabel.setBorder(BorderFactory.createEmptyBorder(10, 0, 5, 0));
                    optionPanel.add(lineLabel);
                }

                // Ajoute l'arrêt
                JLabel stopLabel = new JLabel("• " + ps.stop.lname);
                stopLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
                stopLabel.setBorder(BorderFactory.createEmptyBorder(2, 10, 2, 0));
                optionPanel.add(stopLabel);
            }

            // 3) Listener pour redessiner sur la carte et mettre à jour le temps
            optionPanel.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    drawPath(route);
                    String timeText = String.format("%d min %d s", min, sec);
                    travelTimeLabel.setText(timeText);
                    highlightSelectedOption(optionPanel);
                }
            });

            mainBox.add(optionPanel);
            mainBox.add(Box.createRigidArea(new Dimension(0, 5)));
        }

        path.add(mainBox);
        path.revalidate();
        path.repaint();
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
        if (path == null || path.isEmpty()) {
            return;
        }

        List<GeoPosition> routePoints = new ArrayList<>();
        List<StopEntry> stopsList = new ArrayList<>();
        Set<Waypoint> waypoints = new HashSet<>();

        for (PathState stopState : path) {
            StopEntry stop = stopState.stop;
            routePoints.add(new GeoPosition(stop.latitude, stop.longitude));
            stopsList.add(stop);
        }

        // Ajout des waypoints de départ et de destination
        StopEntry start = path.get(0).stop;
        StopEntry end = path.get(path.size() - 1).stop;
       // GeoPosition startpos = new GeoPosition(start.latitude,start.longitude); 
       // GeoPosition endpos=new GeoPosition(end.latitude,end.longitude);
        //mapViewer.zoomToBestFit(new HashSet(List.of(startpos,endpos)), 0.7);
        
        waypoints.add(new DefaultWaypoint(new GeoPosition(start.latitude, start.longitude)));
        waypoints.add(new DefaultWaypoint(new GeoPosition(end.latitude, end.longitude)));

        // Création du painter pour le tracé
        PathDrawing routePainter = new PathDrawing(routePoints, path, startInput.getText(), endInput.getText());

        // Création du painter pour les waypoints
        WaypointPainter<Waypoint> waypointPainter = new WaypointPainter<>();
        waypointPainter.setWaypoints(waypoints);

        // Superposition des deux painters
        compoundPainter = new CompoundPainter<>();
        compoundPainter.setPainters(routePainter, waypointPainter);
        mapViewer.setOverlayPainter(compoundPainter);

        // Pour recentrer vers le chemin

        target = new HashSet<>(routePoints); // transforme en hash pour passer de list à set
        if (target.size() >= 2) {
            mapViewer.zoomToBestFit(target, 0.7);
        } else {
            mapViewer.setAddressLocation(target.iterator().next());
        }

        // pour mettre à jour la carte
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
    	public void handleUpdate();
    	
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

	
    
   

    private void slowZoom(int targetZoom, Point mousePoint, GeoPosition positionNow) {
        int currentZoom = mapViewer.getZoom();
        int direction = Integer.compare(targetZoom, currentZoom);
        if (direction == 0)
            return;
        Timer timer = new Timer(85, null);
        timer.addActionListener(e -> {
            int zoom = mapViewer.getZoom();
            if (zoom == targetZoom) {
                ((Timer) e.getSource()).stop();
            } else {
                zoomPoint(zoom + direction, mousePoint, positionNow);
            }
        });
        timer.start();
    }

    private void zoomPoint(int zoom, Point mousePoint, GeoPosition positionNow) {
        GeoPosition positionBeforeZoom = mapViewer.convertPointToGeoPosition(mousePoint);
        mapViewer.setZoom(zoom);
        GeoPosition positionAfterZoom = mapViewer.convertPointToGeoPosition(mousePoint);
        // Calculer la différence entre les coordonnées geographiques pointées par la
        // souris avant et après le zoom
        double latitudeReposition = positionBeforeZoom.getLatitude() - positionAfterZoom.getLatitude();
        double longitudeReposition = positionBeforeZoom.getLongitude() - positionAfterZoom.getLongitude();
        // Récupérer la position actuelle de la carte et la mettre à jour
        GeoPosition centerNow = mapViewer.getCenterPosition();
        GeoPosition newCenter = new GeoPosition(centerNow.getLatitude() + latitudeReposition,
                centerNow.getLongitude() + longitudeReposition);
        mapViewer.setCenterPosition(newCenter);
    }

    // Efface le chemin dessiné sur la carte
    private void clearPath() {
        if (compoundPainter != null) {
            mapViewer.setOverlayPainter(null);
            compoundPainter = null;
        }
    }

}
