package fr.u_paris.gla.tuktuk.mvc;

import java.awt.*;
import java.beans.PropertyChangeEvent;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import javax.swing.*;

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
import fr.u_paris.gla.tuktuk.idfm.Itinerary.PathState;

public final class ViewImpl implements View {
    private JFrame frame;
    private JPanel menuPanel;
    private CompletableTextField startInput;
    private CompletableTextField endInput;
    private JButton submitButton;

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
        //menuPanel.setPreferredSize(new Dimension(260, frame.getHeight()));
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
        searchPanel.add(submitButton);
       // frame.add(menuPanel, BorderLayout.WEST);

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
        mapViewer.addMouseWheelListener(e -> {
            int roll = e.getWheelRotation(); 
            int currentZoom = mapViewer.getZoom();
            int targetZoom = Math.max(1, Math.min(10, currentZoom - roll)); 
            slowZoom(targetZoom);
        });


        // Boutons zoom in / zoom out
        JPanel zoomPanel = new JPanel();
        zoomPanel.setLayout(new BoxLayout(zoomPanel, BoxLayout.Y_AXIS)); //position verticale
        zoomPanel.setOpaque(false); // transparent to not hide a part of the map

        JButton zoomInButton = new JButton("+");
        JButton zoomOutButton = new JButton("-");

        zoomInButton.addActionListener(e -> {
            int zoom = mapViewer.getZoom();
            mapViewer.setZoom(Math.max(zoom - 1, 0));
        });

        zoomOutButton.addActionListener(e -> {
            int zoom = mapViewer.getZoom();
            mapViewer.setZoom(Math.min(zoom + 1, 20));
        });

        // Add to the panel
        zoomPanel.add(zoomInButton);
        zoomPanel.add(zoomOutButton);

        // Add le panel zoom to the right panel (map)
        mapViewer.setLayout(new BorderLayout());
        mapViewer.add(zoomPanel, BorderLayout.EAST); // top right corner

        // Ajout des composants dans la fenêtre
      

        // too general, not precise enough
        //frame.add(menuPanel, BorderLayout.WEST);
        //frame.add(mapViewer, BorderLayout.CENTER);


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


        // Pour recentrer vers le chemin 
        Set<GeoPosition> target = new HashSet<>(routePoints); // transforme en hash pour passer de list à set
        mapViewer.zoomToBestFit(target, 0.7);


        // pour mettre à jour la carte
        mapViewer.repaint();
    }

    private void slowZoom(int targetZoom) {
        int currentZoom = mapViewer.getZoom();
        int direction = Integer.compare(targetZoom, currentZoom);
        if (direction == 0) return;
        Timer timer = new Timer(85, null); 
        timer.addActionListener(e -> {
            int zoom = mapViewer.getZoom();
            if (zoom == targetZoom) {
                ((Timer) e.getSource()).stop();
            } else {
                mapViewer.setZoom(zoom + direction);
            }
        });
        timer.start();
    }

}
