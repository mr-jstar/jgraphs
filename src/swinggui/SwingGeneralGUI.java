/*
 * Do what you want with this file
 */
package swinggui;

/**
 *
 * @author jstar
 */
import fem.mesh.IMesh;
import graphs.AllToAllGraphPaths;
import graphs.Edge;
import graphs.Graph;
import graphs.GraphAlgorithms;
import graphs.GraphIO;
import graphs.GridGraph;
import graphs.SingleSourceGraphPaths;
import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.ComponentEvent;
import java.awt.event.ComponentListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowEvent;
import java.awt.event.WindowListener;
import java.awt.geom.Rectangle2D;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.Reader;
import static java.lang.Integer.max;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class SwingGeneralGUI extends JFrame {

    final static String[] algorithms = {
        "BFS", "DFS Recursive", "DFS Iterative",
        "Dijkstra", "Bellman-Ford", "Floyd-Warshall",
        "Prim", "Prim_CLRS", "Kruskal", "Kruskal_DSU",
        "Kernighan-Lin"
    };

    final static int KERNIGHAN_LIN_ITER_LIMIT = 32;

    final private String vertexScaleViewLabelTxt = "Color scale for vertices (distance): ";
    final private String edgeScaleViewLabelTxt = "Color scale for edges (weights): ";

    final static int DEFAULTWIDTH = 2000;
    final static int DEFAULTHEIGHT = DEFAULTWIDTH - 200;

    private static final int[] sizes = {12, 18, 24};
    private static final Font[] fonts = FontFactory.makeFonts("SansSerif", Font.PLAIN, sizes);
    private static Font currentFont = fonts[fonts.length / 2];

    private static boolean vertexNumbers;
    private static boolean edgeWeights;

    final static int BASICNODESIZE = 10;

    private int leftSep = 3 * BASICNODESIZE;
    private int topSep = 3 * BASICNODESIZE;
    private double minWght = 0;
    private double maxWght = 20;

    private JTextField gridSizeTextField, edgeWeightRangeTextField, edgesPerVertexTextField;
    final private JLabel vertexColorMapLabel, edgeColorMapLabel;

    private Graph graph;
    private IMesh mesh;

    private GraphView graphView;
    private JPanel canvas;

    private final ColorMap edgeCM = new ColorMap(minWght, maxWght);

    private double edgesPerVertex = 4;

    private ColorMap vertexCM;
    private JLabel vertexScaleViewLabel;
    private JLabel edgeScaleViewLabel;

    private ButtonGroup algGroup;
    private JPanel algPanel;

    private SingleSourceGraphPaths pathsSS = null;
    private AllToAllGraphPaths pathsAll = null;
    private Graph mst = null;

    private List<Thread> runningAlgorithms = new ArrayList<>();

    private List<Edge> division = new ArrayList<>();
    private final Set<Integer> halfA = new HashSet<>(), halfB = new HashSet<>();

    private String lastUsedDirectory = ".";

    ActionListener generateGridGraph = new ActionListener() {
        @Override
        public void actionPerformed(ActionEvent e) {
            try {
                String[] cr = gridSizeTextField.getText().split("\\s*x\\s*");
                String[] mx = edgeWeightRangeTextField.getText().split("\\s*:\\s*");
                minWght = Double.parseDouble(mx[0]);
                maxWght = Double.parseDouble(mx[1]);
                edgeScaleViewLabel.setText(edgeScaleViewLabelTxt + "" + String.format("%.3g", minWght) + "--" + String.format("%.3g", maxWght));
                edgeCM.setMin(minWght);
                edgeCM.setMax(maxWght);
                edgesPerVertex = Double.parseDouble(edgesPerVertexTextField.getText());
                long start = System.nanoTime();
                graph = new GridGraph(Integer.parseInt(cr[0]), Integer.parseInt(cr[1]), minWght, maxWght, edgesPerVertex);
                graphView = new GridGraphView((GridGraph) graph);
                edgeColorMapLabel.setIcon(new ImageIcon(edgeCM.createColorScaleImage(300, 20, SwingConstants.HORIZONTAL)));
                long finish = System.nanoTime();
                System.out.println((finish - start) / 1000 + " microseconds");
                clearWorkspace();
                vertexScaleViewLabel.setText(vertexScaleViewLabelTxt + " - none - ");
                System.out.println("Draw graph " + ((GridGraph) graph).getNumColumns() + "x" + ((GridGraph) graph).getNumRows());
                drawGraph(canvas.getGraphics(), canvas.getWidth(), canvas.getHeight());
            } catch (Exception ex) {
                error(ex.getClass() + ": " + ex.getMessage());
            }
        }

    };

    public SwingGeneralGUI() {
        // Set up the frame
        setTitle("Swing Graph GUI");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(DEFAULTWIDTH, DEFAULTHEIGHT);

        /*
        JMenu guiOpts = new JMenu("GUI options");
        ButtonGroup fgroup = new ButtonGroup();
        guiOpts.add(new JMenuItem("Font size"));
        for (Font f : fonts) {
            JRadioButtonMenuItem fontOpt = new JRadioButtonMenuItem("\t\t\t" + String.valueOf(f.getSize()));
            final Font cf = f;
            fontOpt.addActionListener(e -> {
                currentFont = cf;
                setFontRecursively(this, currentFont);
                UIManager.put("OptionPane.messageFont", currentFont);
                UIManager.put("OptionPane.buttonFont", currentFont);
                UIManager.put("OptionPane.messageFont", currentFont);
            });
            fontOpt.setSelected(f == currentFont);
            fgroup.add(fontOpt);
            guiOpts.add(fontOpt);
        }
        JMenuBar menuBar = new JMenuBar();
        menuBar.add(guiOpts);
        setJMenuBar(menuBar);
         */
        setLayout(new BorderLayout());

        JLabel gridLabel = new JLabel("Grid (r x c):");
        gridSizeTextField = new JTextField(10);
        gridSizeTextField.setText("10 x 10");
        gridSizeTextField.addActionListener(generateGridGraph);

        JLabel edgeLabel = new JLabel("Edge weight range:");
        edgeWeightRangeTextField = new JTextField(10);
        edgeWeightRangeTextField.setText("0 : 20");

        JLabel vertexLabel = new JLabel("Edges per vertex:");
        edgesPerVertexTextField = new JTextField(5);
        edgesPerVertexTextField.setText("4");

        JButton generateButton = new JButton("Generate");
        generateButton.addActionListener(generateGridGraph);

        JButton redrawButton = new JButton("Redraw");
        redrawButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                System.out.println("Redraw graph");
                redrawContent(e);
            }
        });
        JButton deleteButton = new JButton("Delete");
        deleteButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                System.out.println("Delete graph");
                clearWorkspace();
                vertexScaleViewLabel.setText(vertexScaleViewLabelTxt + " - none - ");
                edgeColorMapLabel.setIcon(null);
                vertexColorMapLabel.setIcon(null);
                drawGraph(canvas.getGraphics(), canvas.getWidth(), canvas.getHeight());
            }
        });
        JButton saveButton = new JButton("Save");
        saveButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent event) {
                if (graph != null && graph instanceof GridGraph gridGraph) {
                    JFileChooser fileChooser = new JFileChooser(lastUsedDirectory);
                    changeFontSize(6f, fileChooser);
                    if (fileChooser.showSaveDialog(SwingGeneralGUI.this) == JFileChooser.APPROVE_OPTION) {
                        File file = fileChooser.getSelectedFile();
                        lastUsedDirectory = file.getParent();
                        System.out.println("Save graph");
                        try {
                            GraphIO.saveGridGraph(gridGraph, new PrintWriter(file));
                        } catch (IOException e) {
                            error("GRAPH NOT SAVED: " + e.getLocalizedMessage());
                        }
                    }
                }
            }
        });
        JButton exportGraphButton = new JButton("Export graph");
        exportGraphButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent event) {
                if (graph != null && graph instanceof GridGraph gridGraph) {
                    JFileChooser fileChooser = new JFileChooser(lastUsedDirectory);
                    changeFontSize(6f, fileChooser);
                    if (fileChooser.showSaveDialog(SwingGeneralGUI.this) == JFileChooser.APPROVE_OPTION) {
                        File file = fileChooser.getSelectedFile();
                        lastUsedDirectory = file.getParent();
                        System.out.println("Save graph: " + gridGraph.getNumRows() + " rows & " + gridGraph.getNumColumns() + " columns.");
                        try {
                            double[] xy = new double[gridGraph.getNumVertices() * 2];
                            int n = 0;
                            int div = max(gridGraph.getNumRows(), gridGraph.getNumColumns());
                            for (int i = 0; i < gridGraph.getNumVertices(); i++) {
                                int r = gridGraph.row(i), c = gridGraph.col(i);
                                xy[2 * i + 1] = 1.0 * r / (div - 1);
                                xy[2 * i] = 1.0 * c / (div - 1);
                            }
                            GraphIO.saveBasicGraph(gridGraph, new PrintWriter(file), xy);
                        } catch (IOException e) {
                            error("GRAPH NOT SAVED: " + e.getLocalizedMessage());
                        }
                    }
                }
            }
        });
        JButton exportEdgesButton = new JButton("Export edge list");
        exportEdgesButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent event) {
                if (graph != null && graph instanceof GridGraph gridGraph) {
                    JFileChooser fileChooser = new JFileChooser(lastUsedDirectory);
                    changeFontSize(6f, fileChooser);
                    if (fileChooser.showSaveDialog(SwingGeneralGUI.this) == JFileChooser.APPROVE_OPTION) {
                        File file = fileChooser.getSelectedFile();
                        lastUsedDirectory = file.getParent();
                        System.out.println("Save edge list");
                        try {
                            GraphIO.saveEdgeList(gridGraph, new PrintWriter(file));
                        } catch (IOException e) {
                            error("GRAPH NOT SAVED: " + e.getLocalizedMessage());
                        }
                    }
                }
            }
        });
        JButton loadButton = new JButton("Load");
        loadButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent event) {
                JFileChooser fileChooser = new JFileChooser(lastUsedDirectory);
                changeFontSize(6f, fileChooser);
                if (fileChooser.showOpenDialog(SwingGeneralGUI.this) == JFileChooser.APPROVE_OPTION) {
                    File file = fileChooser.getSelectedFile();
                    lastUsedDirectory = file.getParent();
                    String name = file.getName();
                    clearWorkspace();
                    // check if this is a triangle mesh
                    if (name.endsWith(".poly") || name.endsWith(".vertex") || name.endsWith(".ele")) {
                        System.out.println("Load mesh");
                        try {
                            mesh = fem.Util.loadTriangleMesh(file.getAbsolutePath());
                            graph = fem.Util.graphOfIMesh(mesh);
                            graphView = new MeshGraphView(mesh);
                            minWght = graph.getMinEdgeWeight();
                            maxWght = graph.getMaxEdgeWeight();
                            edgeWeightRangeTextField.setText(String.format(Locale.US, "%.3g", minWght) + " : " + String.format(Locale.US, "%.3g", maxWght));
                            edgeScaleViewLabel.setText(edgeScaleViewLabelTxt + String.format(Locale.US, "%.3g", minWght) + "--" + String.format(Locale.US, "%.3g", maxWght));
                            edgeCM.setMin(minWght);
                            edgeCM.setMax(maxWght);
                            edgeColorMapLabel.setIcon(new ImageIcon(edgeCM.createColorScaleImage(300, 20, SwingConstants.HORIZONTAL)));
                            drawGraph(canvas.getGraphics(), canvas.getWidth(), canvas.getHeight());
                            stopRunningAlgorithms();
                        } catch (Exception ex) {
                            error("GRAPH NOT LOADED: " + ex.getLocalizedMessage());
                            return;
                        }
                    } else {
                        // not a mesh - try possible graph formats
                        System.out.println("Try to load a grid graph");
                        clearWorkspace();
                        try {
                            try (Reader r = new FileReader(file)) {
                                graph = GraphIO.readGridGraph(r);
                                graphView = new GridGraphView((GridGraph) graph);
                            }
                            gridSizeTextField.setText(((GridGraph) graph).getNumColumns() + " x " + ((GridGraph) graph).getNumRows());
                            minWght = graph.getMinEdgeWeight();
                            maxWght = graph.getMaxEdgeWeight();
                            edgeWeightRangeTextField.setText(String.format("%.3g", minWght) + " : " + String.format("%.3g", maxWght));
                            edgeScaleViewLabel.setText(edgeScaleViewLabelTxt + String.format("%.3g", minWght) + "--" + String.format("%.3g", maxWght));
                            edgeCM.setMin(minWght);
                            edgeCM.setMax(maxWght);
                            edgeColorMapLabel.setIcon(new ImageIcon(edgeCM.createColorScaleImage(300, 20, SwingConstants.HORIZONTAL)));
                            drawGraph(canvas.getGraphics(), canvas.getWidth(), canvas.getHeight());
                            return;
                        } catch (IOException ex) {
                            //error("GRAPH NOT LOADED: " + ex.getLocalizedMessage());
                            System.out.println("\t - failed.");
                        }
                        // if here - failed to read GridGraph
                        System.out.println("Try to load adjacency list");
                        try {
                            try (Reader r = new FileReader(file)) {
                                graph = GraphIO.readAdjacencyList(r);
                                graphView = new AnyGraphView((GridGraph) graph);
                            }
                            gridSizeTextField.setText("not a grid");
                            minWght = graph.getMinEdgeWeight();
                            maxWght = graph.getMaxEdgeWeight();
                            edgeWeightRangeTextField.setText(String.format("%.3g", minWght) + " : " + String.format("%.3g", maxWght));
                            edgeScaleViewLabel.setText(edgeScaleViewLabelTxt + String.format("%.3g", minWght) + "--" + String.format("%.3g", maxWght));
                            edgeCM.setMin(minWght);
                            edgeCM.setMax(maxWght);
                            edgeColorMapLabel.setIcon(new ImageIcon(edgeCM.createColorScaleImage(300, 20, SwingConstants.HORIZONTAL)));
                            drawGraph(canvas.getGraphics(), canvas.getWidth(), canvas.getHeight());
                            return;
                        } catch (IOException ex) {
                            //error("GRAPH NOT LOADED: " + ex.getLocalizedMessage());
                            System.out.println("\t - failed.");
                        }
                        // if here - failed to read GridGraph and failed to load adjacency list
                        System.out.println("Try to load edge list");
                        try {
                            try (Reader r = new FileReader(file)) {
                                graph = GraphIO.readEdgeList(r);
                                graphView = new AnyGraphView(graph);
                            }
                            gridSizeTextField.setText("not a grid");
                            minWght = graph.getMinEdgeWeight();
                            maxWght = graph.getMaxEdgeWeight();
                            edgeWeightRangeTextField.setText(String.format("%.3g", minWght) + " : " + String.format("%.3g", maxWght));
                            edgeScaleViewLabel.setText(edgeScaleViewLabelTxt + String.format("%.3g", minWght) + "--" + String.format("%.3g", maxWght));
                            edgeCM.setMin(minWght);
                            edgeCM.setMax(maxWght);
                            edgeColorMapLabel.setIcon(new ImageIcon(edgeCM.createColorScaleImage(300, 20, SwingConstants.HORIZONTAL)));
                            drawGraph(canvas.getGraphics(), canvas.getWidth(), canvas.getHeight());
                            return;
                        } catch (IOException ex) {
                            System.out.println("\t - failed.");
                            error("GRAPH NOT LOADED: " + ex.getLocalizedMessage());
                            System.out.println("GRAPH NOT LOADED: " + ex.getLocalizedMessage());
                            return;
                        }
                    }
                    System.out.println("\t - success.");
                }
            }
        });
        JButton exitButton = new JButton("Exit");
        exitButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                System.exit(0);
            }

        });
        exitButton.setToolTipText("Will exit without saving anything!");

        JPanel generatePanel = new JPanel();
        generatePanel.setBackground(Color.LIGHT_GRAY);
        generatePanel.add(gridLabel);
        generatePanel.add(gridSizeTextField);
        generatePanel.add(edgeLabel);
        generatePanel.add(edgeWeightRangeTextField);
        generatePanel.add(vertexLabel);
        generatePanel.add(edgesPerVertexTextField);
        generatePanel.add(generateButton);

        JPanel controlPanel = new JPanel();
        controlPanel.add(generatePanel);
        controlPanel.add(redrawButton);
        controlPanel.add(deleteButton);
        controlPanel.add(saveButton);
        controlPanel.add(exportGraphButton);
        controlPanel.add(exportEdgesButton);
        controlPanel.add(loadButton);
        controlPanel.add(exitButton);
        changeFontSize(6f, controlPanel);
        vertexScaleViewLabel = new JLabel(vertexScaleViewLabelTxt + " - none - ");
        edgeScaleViewLabel = new JLabel(edgeScaleViewLabelTxt + " - none - ");
        JPanel scales = new JPanel();
        scales.setLayout(new FlowLayout(FlowLayout.CENTER, 20, 0));
        scales.setBackground(Color.LIGHT_GRAY);
        scales.add(vertexScaleViewLabel);
        vertexColorMapLabel = new JLabel();
        scales.add(vertexColorMapLabel);
        scales.add(edgeScaleViewLabel);
        edgeColorMapLabel = new JLabel();
        scales.add(edgeColorMapLabel);
        changeFontSize(6f, scales);

        algGroup = new ButtonGroup();
        String aToolTip = " Click the vertex you want to start with.";
        JPanel abPanel = new JPanel();
        abPanel.setLayout(new FlowLayout(FlowLayout.CENTER, 5, 0));
        JMenu aM = new JMenu("Algorithms");
        aM.setFont(currentFont);
        for (String s : algorithms) {
            JRadioButton aB = new JRadioButton(s);
            aB.setActionCommand(s);
            algGroup.add(aB);
            aB.setSelected(true);
            aB.setToolTipText(aToolTip);
            abPanel.add(aB);
            JMenuItem ami = new JMenuItem(s);
            ami.setFont(currentFont);
            ami.addActionListener(e -> {
                aB.setSelected(true);
                SwingUtilities.invokeLater(()->redrawContent(e));
            });
            aM.add(ami);
        }
        abPanel.setToolTipText(aToolTip);
        algPanel = new JPanel();
        algPanel.setBackground(Color.LIGHT_GRAY);
        JButton cancelButton = new JButton("Cancel");
        cancelButton.addActionListener((e) -> clearWorkspace());
        algPanel.add(cancelButton);
        algPanel.add(new JLabel("Algorithm: "));
        algPanel.add(abPanel);
        algPanel.add(new JLabel(aToolTip));
        changeFontSize(6f, algPanel);

        JPanel topPanel = new JPanel();
        topPanel.setLayout(new BorderLayout());
        topPanel.add(controlPanel, BorderLayout.NORTH);
        topPanel.add(scales, BorderLayout.SOUTH);

        JMenuBar menuBar = new JMenuBar();

        JButton[] btns = {
            generateButton, redrawButton, deleteButton,
            saveButton, exportGraphButton, exportEdgesButton, loadButton,
            exitButton
        };

        addToMenuBar(menuBar, "Graph", btns, currentFont);

        menuBar.add(aM);

        JMenu guiOpts = new JMenu("GUI options");
        guiOpts.setFont(currentFont);
        ButtonGroup fgroup = new ButtonGroup();
        guiOpts.add(new JMenuItem("Font size"));
        for (Font f : fonts) {
            JRadioButtonMenuItem fontOpt = new JRadioButtonMenuItem("\t\t\t" + String.valueOf(f.getSize()));
            final Font cf = f;
            fontOpt.addActionListener(e -> {
                currentFont = cf;
                setFontRecursively(this, currentFont);
                UIManager.put("OptionPane.messageFont", currentFont);
                UIManager.put("OptionPane.buttonFont", currentFont);
                UIManager.put("OptionPane.messageFont", currentFont);
            });
            fontOpt.setSelected(f == currentFont);
            fontOpt.setFont(currentFont);
            fgroup.add(fontOpt);
            guiOpts.add(fontOpt);
        }
        JCheckBox showVertexNumbers = new JCheckBox("Show vertices' numbers");
        showVertexNumbers.setFont(currentFont);
        showVertexNumbers.addActionListener(e -> {
            vertexNumbers = !vertexNumbers;;
            SwingUtilities.invokeLater(()->redrawContent(e));
        });
        guiOpts.add(showVertexNumbers);
        JCheckBox showEdgeWeights = new JCheckBox("Show edges' weights");
        showEdgeWeights.setFont(currentFont);
        showEdgeWeights.addActionListener(e -> {
            edgeWeights = !edgeWeights;
            SwingUtilities.invokeLater(()->redrawContent(e));
        });
        guiOpts.add(showEdgeWeights);

        menuBar.add(guiOpts);
        setJMenuBar(menuBar);

        canvas = new JPanel();
        canvas.setSize(DEFAULTWIDTH, DEFAULTHEIGHT);
        canvas.addComponentListener(new ComponentListener() {
            @Override
            public void componentResized(ComponentEvent ce) {
                redrawContent(ce);
            }

            @Override
            public void componentMoved(ComponentEvent ce) {
                redrawContent(ce);
            }

            @Override
            public void componentShown(ComponentEvent ce) {
                redrawContent(ce);
            }

            @Override
            public void componentHidden(ComponentEvent ce) {
            }

        });
        canvas.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (graphView == null) {
                    return;
                }

                int vertexNum = graphView.getVertexNum(e.getX(), e.getY());

                for (Thread t : runningAlgorithms) {
                    if (t.isAlive()) {
                        error("Something still running!");
                        return;
                    }
                }

                System.out.println("(" + e.getX() + "," + e.getY() + ") -> " + vertexNum);

                //String selectedtAlgorithm = algorithms.getSelectionModel().getSelectedItem();
                String selectedtAlgorithm = algGroup.getSelection().getActionCommand();
                if (selectedtAlgorithm == null) {
                    selectedtAlgorithm = "";
                } else {
                    algPanel.setForeground(Color.GREEN);
                    algPanel.repaint();
                    System.err.println(selectedtAlgorithm);
                }
                try {
                    if (graph != null && vertexNum >= 0) {
                        System.out.println("Vertex # " + vertexNum);
                        if (e.getButton() == MouseEvent.BUTTON1) {
                            clearWorkspace();
                            if (selectedtAlgorithm.equals("Dijkstra")) {
                                System.out.println("Dijkstra");
                                long start = System.nanoTime();
                                pathsSS = GraphAlgorithms.dijkstra(graph, vertexNum);
                                long finish = System.nanoTime();
                                System.out.println("Dijkstra: " + (finish - start) / 1e6 + " miliseconds");
                                mst = null;
                                pathsAll = null;
                            } else if (selectedtAlgorithm.equals("Bellman-Ford")) {
                                Thread t = new Thread() {
                                    {
                                        setDaemon(true);
                                    }

                                    @Override
                                    public void run() {
                                        canvas.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
                                        System.out.println("Bellman-Ford");
                                        long start = System.nanoTime();
                                        pathsSS = GraphAlgorithms.bellmanFord(graph, vertexNum);
                                        long finish = System.nanoTime();
                                        System.out.println("Bellman-Ford: " + (finish - start) / 1e6 + " miliseconds");
                                        mst = null;
                                        pathsAll = null;
                                        drawGraph(canvas.getGraphics(), canvas.getWidth(), canvas.getHeight());
                                        System.out.println("Bellman-Ford" + " finished.");
                                    }
                                };
                                t.start();
                                runningAlgorithms.add(t);
                            } else if (selectedtAlgorithm.equals("Floyd-Warshall")) {
                                Thread t = new Thread() {
                                    {
                                        setDaemon(true);
                                    }

                                    @Override
                                    public void run() {
                                        canvas.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
                                        System.out.println("Floyd-Warshall");
                                        long start = System.nanoTime();
                                        pathsAll = GraphAlgorithms.floydWarshall(graph);
                                        long finish = System.nanoTime();
                                        System.out.println("Floyd-Warshall: " + (finish - start) / 1e6 + " miliseconds");
                                        pathsSS = pathsAll.getSSPaths(vertexNum);
                                        mst = null;
                                        drawGraph(canvas.getGraphics(), canvas.getWidth(), canvas.getHeight());
                                        System.out.println("Floyd-Warshall" + " finished.");
                                    }
                                };
                                t.start();
                                runningAlgorithms.add(t);
                            } else if (selectedtAlgorithm.equals("BFS")) {
                                System.out.println("BFS");
                                long start = System.nanoTime();
                                pathsSS = GraphAlgorithms.bfs(graph, vertexNum);
                                long finish = System.nanoTime();
                                System.out.println("BFS:" + (finish - start) / 1e6 + " miliseconds");
                                mst = null;
                                pathsAll = null;
                            } else if (selectedtAlgorithm.equals("DFS Recursive")) {
                                System.out.println("DFS Recursive");
                                long start = System.nanoTime();
                                pathsSS = GraphAlgorithms.dfs(graph);
                                long finish = System.nanoTime();
                                System.out.println("DFS Recursive: " + (finish - start) / 1e6 + " miliseconds");
                                mst = null;
                                pathsAll = null;
                            } else if (selectedtAlgorithm.equals("DFS Iterative")) {
                                System.out.println("Iterative DFS");
                                long start = System.nanoTime();
                                pathsSS = GraphAlgorithms.dfs_iterative(graph);
                                long finish = System.nanoTime();
                                System.out.println("DFS Iterative: " + (finish - start) / 1e6 + " miliseconds");
                                mst = null;
                                pathsAll = null;
                            } else if (selectedtAlgorithm.equals("Kruskal")) {
                                System.out.println("MST by Kruskal");
                                long start = System.nanoTime();
                                mst = GraphAlgorithms.kruskal(graph);
                                long finish = System.nanoTime();
                                System.out.println((finish - start) / 1e6 + " miliseconds");
                                if (graph instanceof GridGraph) {
                                    GraphIO.saveGridGraph(new GridGraph(((GridGraph) graph).getNumColumns(), ((GridGraph) graph).getNumRows(), mst), new PrintWriter(new File("LastMST")));
                                }
                                System.out.println("MST generated and saved as GridGraph to file \"LastMST\"");
                                pathsSS = null;
                                pathsAll = null;
                            } else if (selectedtAlgorithm.equals("Kruskal_DSU")) {
                                System.out.println("MST by Kruskal_DSU");
                                long start = System.nanoTime();
                                mst = GraphAlgorithms.kruskalDSU(graph);
                                long finish = System.nanoTime();
                                System.out.println((finish - start) / 1e6 + " miliseconds");
                                if (graph instanceof GridGraph) {
                                    GraphIO.saveGridGraph(new GridGraph(((GridGraph) graph).getNumColumns(), ((GridGraph) graph).getNumRows(), mst), new PrintWriter(new File("LastMST")));
                                }
                                System.out.println("MST generated and saved as GridGraph to file \"LastMST\"");
                                pathsSS = null;
                                pathsAll = null;
                            } else if (selectedtAlgorithm.equals("Prim")) {
                                Thread t = new Thread() {
                                    {
                                        setDaemon(true);
                                    }

                                    @Override
                                    public void run() {
                                        canvas.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
                                        System.out.println("MST by Prim");
                                        long start = System.nanoTime();
                                        mst = GraphAlgorithms.prim(graph);
                                        long finish = System.nanoTime();
                                        System.out.println("MST generated in " + (finish - start) / 1e6 + " miliseconds");
                                        if (graph instanceof GridGraph) {
                                            try {
                                                GraphIO.saveGridGraph(new GridGraph(((GridGraph) graph).getNumColumns(), ((GridGraph) graph).getNumRows(), mst), new PrintWriter(new File("LastMST")));
                                                System.out.println("MST saved as GridGraph to file \"LastMST\"");
                                            } catch (IOException ex) {
                                                error("MST not saved: " + ex.getLocalizedMessage());
                                            }
                                        }
                                        pathsSS = null;
                                        pathsAll = null;
                                        //drawGraph(canvas.getGraphics(), canvas.getWidth(), canvas.getHeight());
                                        System.out.println("Prim" + " finished");
                                    }
                                };
                                t.start();
                                runningAlgorithms.add(t);
                            } else if (selectedtAlgorithm.equals("Prim_CLRS")) {
                                Thread t = new Thread() {
                                    {
                                        setDaemon(true);
                                    }

                                    @Override
                                    public void run() {
                                        canvas.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
                                        System.out.println("MST by Prim");
                                        long start = System.nanoTime();
                                        mst = GraphAlgorithms.classical_prim(graph);
                                        long finish = System.nanoTime();
                                        System.out.println("MST generated in " + (finish - start) / 1e6 + " miliseconds");
                                        if (graph instanceof GridGraph) {
                                            try {
                                                GraphIO.saveGridGraph(new GridGraph(((GridGraph) graph).getNumColumns(), ((GridGraph) graph).getNumRows(), mst), new PrintWriter(new File("LastMST")));
                                                System.out.println("MST saved as GridGraph to file \"LastMST\"");
                                            } catch (IOException ex) {
                                                error("MST not saved: " + ex.getLocalizedMessage());
                                            }
                                        }
                                        pathsSS = null;
                                        pathsAll = null;
                                        System.out.println("Prim_CLRS" + " finished");
                                    }
                                };
                                t.start();
                                runningAlgorithms.add(t);
                            } else if (selectedtAlgorithm.equals("Kernighan-Lin")) {
                                Thread t = new Thread() {
                                    {
                                        setDaemon(true);
                                    }

                                    @Override
                                    public void run() {
                                        canvas.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
                                        System.out.println("Kernighan-Lin");
                                        long start = System.nanoTime();
                                        List<List<Edge>> klResults = GraphAlgorithms.partition_Kernighan_Lin(graph, vertexNum, KERNIGHAN_LIN_ITER_LIMIT);
                                        if (klResults != null) {
                                            division = klResults.get(0);
                                            GraphAlgorithms.edgeListToVertexSet(klResults.get(1), halfA);
                                            GraphAlgorithms.edgeListToVertexSet(klResults.get(2), halfB);
                                            long finish = System.nanoTime();
                                            System.out.println("Kernighan-Lin:" + (finish - start) / 1e6 + " miliseconds");
                                            canvas.setCursor(Cursor.getDefaultCursor());
                                            pathsSS = null;
                                            pathsAll = null;
                                            drawGraph(canvas.getGraphics(), canvas.getWidth(), canvas.getHeight());
                                            System.out.println("Kernighan-Lin" + " finished");
                                        }
                                    }
                                };
                                t.start();
                                runningAlgorithms.add(t);
                            }

                            if (pathsSS != null) {
                                colorVertices(canvas.getGraphics());
                                ArrayList<Integer> longestPath = decodePathTo(pathsSS.farthest);
                                printPath(longestPath);
                            } else {
                                vertexScaleViewLabel.setText(vertexScaleViewLabelTxt + " - none - ");
                            }
                            if (mst != null) {
                                drawMST(canvas.getGraphics(), canvas.getWidth(), canvas.getHeight());
                            }
                        }
                        if (e.getButton() == MouseEvent.BUTTON3 && pathsAll != null) {
                            pathsSS = pathsAll.getSSPaths(vertexNum);
                            for (int i = 0; i < pathsSS.p.length; i++) {
                                System.out.print(" " + pathsSS.p[i]);
                            }
                            System.out.println();
                            colorVertices(canvas.getGraphics()
                            );
                        }
                        if (e.getButton() == MouseEvent.BUTTON2) {
                            if (pathsSS != null) {
                                int dn = vertexNum;
                                System.out.println("Path to vertex " + dn);
                                ArrayList<Integer> path = decodePathTo(dn);
                                printPath(path);
                                drawPath(canvas.getGraphics(), path);
                            } else {
                                System.out.println("No paths defined!");
                            }
                        }
                    }
                } catch (Exception ex) {
                    error(ex.getClass() + ": " + ex.getLocalizedMessage());
                    ex.printStackTrace();
                }
                algPanel.setBackground(Color.LIGHT_GRAY);
            }
        });
        add(canvas, BorderLayout.CENTER);

        add(topPanel, BorderLayout.NORTH);

        add(algPanel, BorderLayout.SOUTH);

        addKeyListener(new KeyAdapter() {
            @Override
            public void keyTyped(KeyEvent ke) {
                if (ke.getKeyChar() == '+') {
                    changeFontSize(4f, SwingGeneralGUI.this);
                }
                if (ke.getKeyChar() == '-') {
                    changeFontSize(-4f, SwingGeneralGUI.this);
                }
            }
        });
        addWindowListener(new WindowListener() {
            @Override
            public void windowOpened(WindowEvent e) {
                redrawContent(e);
            }

            @Override
            public void windowClosing(WindowEvent e) {
            }

            @Override
            public void windowClosed(WindowEvent e) {
            }

            @Override
            public void windowIconified(WindowEvent e) {
            }

            @Override
            public void windowDeiconified(WindowEvent e) {
                redrawContent(e);
            }

            @Override
            public void windowActivated(WindowEvent e) {
                redrawContent(e);
            }

            @Override
            public void windowDeactivated(WindowEvent e) {
            }
        });

        (new Thread() {
            {
                setDaemon(true);
            }

            @Override
            public void run() {
                boolean alive = false;
                System.err.println("Watching threads...");
                while (true) {
                    try {
                        sleep(100);
                    } catch (InterruptedException ex) {

                    }
                    if (runningAlgorithms.isEmpty()) {
                        //System.err.println(runningAlgorithms.size() + " running");
                    }
                    for (Thread t : runningAlgorithms) {
                        if (t.isAlive()) {
                            alive = true;
                            System.err.println(t.getName() + " is alive");
                        } else {
                            runningAlgorithms.remove(t);
                            break;
                        }
                    }
                    if (!alive) {
                        canvas.setCursor(Cursor.getDefaultCursor());
                    }
                }
            }
        }).start();
        setFocusable(true);
        requestFocusInWindow();

        // Display the frame
        setVisible(true);
    }

    // Menu bar out of defined buttons
    private JMenuBar addToMenuBar(JMenuBar menuBar, String name, AbstractButton[] btns, Font font) {
        JMenu menu = new JMenu(name);
        menu.setFont(font);

        for (AbstractButton b : btns) {
            JMenuItem newItem = new JMenuItem(b.getText());
            newItem.setFont(font);
            for (ActionListener al : b.getActionListeners()) {
                newItem.addActionListener(al);
            }
            menu.add(newItem);
        }

        menuBar.add(menu);

        return menuBar;
    }

    private static void setFontRecursively(Component comp, Font font) {
        if (comp == null) {
            return;
        }
        comp.setFont(font);
        if (comp instanceof Container container) {
            for (Component child : container.getComponents()) {
                setFontRecursively(child, font);
            }
        }
        // Needs specific navigation, since JMenu does not show menu components as Components
        if (comp instanceof JMenu menu) {
            for (int i = 0; i < menu.getItemCount(); i++) {
                setFontRecursively(menu.getItem(i), font);
            }
        }
    }

    private void redrawContent(Object e) {
        //System.err.println("Redrawing after " + e.getClass());
        drawGraph(canvas.getGraphics(), canvas.getWidth(), canvas.getHeight());
        if (pathsSS != null) {
            colorVertices(canvas.getGraphics());
        } else {
            vertexScaleViewLabel.setText(vertexScaleViewLabelTxt + " - none - ");
        }
    }

    private void clearWorkspace() {
        stopRunningAlgorithms();
        pathsSS = null;
        pathsAll = null;
        division.clear();
        halfA.clear();
        halfB.clear();
        drawGraph(canvas.getGraphics(), canvas.getWidth(), canvas.getHeight());
    }

    private void stopRunningAlgorithms() {
        try {
            for (Thread a : runningAlgorithms) {
                a.interrupt();
            }
            for (Thread a : runningAlgorithms) {
                a.join();
            }
            canvas.setCursor(Cursor.getDefaultCursor());
        } catch (InterruptedException ex) {
            System.err.println(getClass() + ": interrupted while cleaning!?!");
        }
    }

    private void changeFontSize(float by, Container where) {
        for (Component component : where.getComponents()) {
            if (component == null) {
                continue;
            }
            if (component instanceof Container container) {
                changeFontSize(by, container);
            }
            try {
                //System.err.print(component.getClass().getName() + ": " + component.getFont().getSize());
                Font font = component.getFont();
                float size = font.getSize() + by; // Change font size by by units
                component.setFont(font.deriveFont(size));
                //System.err.println(" -> " + component.getFont().getSize());
            } catch (Exception e) {
            }
        }
    }

    private void drawGraph(Graphics g, int width, int height) {
        Graphics2D gc = (Graphics2D) g;

        gc.setColor(Color.BLACK);
        gc.fillRect(0, 0, width, height);
        if (graph == null || graph.getNumVertices() < 1) {
            return;
        } else {
            //System.out.println("Drawing " + graph.getNumVertices() + " vertexs.");
        }
        gc.setColor(Color.GRAY);
        gc.setStroke(new BasicStroke(2));
        graphView.recalculateVertexCoordinates(width, height, BASICNODESIZE, leftSep, topSep);

        for (int n = 0; n < graph.getNumVertices(); n++) {
            Set<Edge> edges = graph.getConnectionsList(n);
            for (Edge e : edges) {
                Color c = edgeCM.getColorForValue(e.getWeight());
                //System.out.println(e.getVertexA() + "--" + e.getVertexB() + " : " + e.getWeight() + "->" + c);
                gc.setColor(c);
                Point vA = graphView.getVertexPosition(e.getVertexA());
                Point vB = graphView.getVertexPosition(e.getVertexB());
                gc.drawLine(vA.x, vA.y, vB.x, vB.y);
                if (edgeWeights) {
                    gc.drawString("" + String.format("%.3g", e.getWeight()), (vA.x + vB.x) / 2, (vA.y + vB.y) / 2);
                }
            }
        }

        if (division.isEmpty()) {
            gc.setColor(Color.DARK_GRAY);
            int vertexSize = graphView.getVertexImageSize();
            for (int p = 0; p < graph.getNumVertices(); p++) {
                Point v = graphView.getVertexPosition(p);
                //System.out.println(p + "@(" + v + ") " + vertexSize);
                gc.fillOval(v.x - vertexSize / 2, v.y - vertexSize / 2, vertexSize, vertexSize);
            }

        } else {
            for (Edge e : division) {
                gc.setColor(Color.BLACK);
                Point vA = graphView.getVertexPosition(e.getVertexA());
                Point vB = graphView.getVertexPosition(e.getVertexB());
                gc.drawLine(vA.x, vA.y, vB.x, vB.y);
            }
            int vertexSize = graphView.getVertexImageSize();
            gc.setColor(Color.RED);
            for (Integer p : halfA) {
                Point v = graphView.getVertexPosition(p);
                //System.out.println(p + "@(" + v + ") " + vertexSize);
                gc.fillOval(v.x - vertexSize / 2, v.y - vertexSize / 2, vertexSize, vertexSize);
            }
            gc.setColor(Color.GREEN);
            for (Integer p : halfB) {
                Point v = graphView.getVertexPosition(p);
                //System.out.println(p + "@(" + v + ") " + vertexSize);
                gc.fillOval(v.x - vertexSize / 2, v.y - vertexSize / 2, vertexSize, vertexSize);
            }
        }
        if (vertexNumbers) {
            gc.setColor(Color.WHITE);
            FontMetrics fm = gc.getFontMetrics();
            for (int n = 0; n < graph.getNumVertices(); n++) {
                Point v = graphView.getVertexPosition(n);
                String str = String.format("%d", n);
                Rectangle2D b = fm.getStringBounds(str, gc);
                gc.drawString(str, (int)(v.x-b.getCenterX()), (int)(v.y-b.getCenterY()));
            }
        }
    }

    private void drawMST(Graphics g, int width, int height) {
        Graphics2D gc = (Graphics2D) g;
        gc.setColor(Color.BLACK);
        gc.fillRect(0, 0, width, height);
        if (graph == null || mst == null || graph.getNumVertices() < 1) {
            return;
        }
        gc.setColor(Color.GRAY);
        gc.setStroke(new BasicStroke(2));
        gc.setStroke(new BasicStroke(2));
        graphView.recalculateVertexCoordinates(width, height, BASICNODESIZE, leftSep, topSep);

        for (int n = 0; n < graph.getNumVertices(); n++) {
            Set<Edge> edges = mst.getConnectionsList(n);
            for (Edge e : edges) {
                Color c = edgeCM.getColorForValue(e.getWeight());
                //System.out.println(e.getVertexA() + "--" + e.getVertexB() + " : " + e.getWeight() + "->" + c);
                gc.setColor(c);
                Point vA = graphView.getVertexPosition(e.getVertexA());
                Point vB = graphView.getVertexPosition(e.getVertexB());
                gc.drawLine(vA.x, vA.y, vB.x, vB.y);
            }
        }
        int vertexSize = graphView.getVertexImageSize();
        for (int p = 0; p < graph.getNumVertices(); p++) {
            Point v = graphView.getVertexPosition(p);
            gc.fillOval(v.x - vertexSize / 2, v.y - vertexSize / 2, vertexSize, vertexSize);
        }
    }

    private void colorVertices(Graphics g) {
        Graphics2D gc = (Graphics2D) g;
        if (graph == null || graph.getNumVertices() < 1) {
            return;
        }
        double[] colors = pathsSS.d;
        vertexCM = new ColorMap(pathsSS.dMin, pathsSS.dMax);
        vertexColorMapLabel.setIcon(new ImageIcon(vertexCM.createColorScaleImage(300, 20, SwingConstants.HORIZONTAL)));
        vertexScaleViewLabel.setText(vertexScaleViewLabelTxt + String.format("%.3g", pathsSS.dMin) + " -- " + String.format("%.3g", pathsSS.dMax));
        int vertexSize = graphView.getVertexImageSize();
        for (int p = 0; p < graph.getNumVertices(); p++) {
            Point v = graphView.getVertexPosition(p);
            gc.setColor(vertexCM.getColorForValue(colors[p]));
            gc.fillOval(v.x - vertexSize / 2, v.y - vertexSize / 2, vertexSize, vertexSize);
        }
    }

    private void drawPath(Graphics g, ArrayList<Integer> path) {
        Graphics2D gc = (Graphics2D) g;
        if (graph == null || graph.getNumVertices() < 1) {
            return;
        }
        gc.setColor(Color.WHITE);
        gc.setStroke(new BasicStroke(4));
        Point vA = graphView.getVertexPosition(path.get(0));
        Point vB;
        for (int i = 1; i < path.size(); i++) {
            vB = graphView.getVertexPosition(path.get(i));
            gc.drawLine(vA.x, vA.y, vB.x, vB.y);
            vA = vB;
        }
    }

    private ArrayList<Integer> decodePathTo(int farthest) {
        ArrayList<Integer> path = new ArrayList<>();
        //restore from last to source
        for (; farthest >= 0; farthest = pathsSS.p[farthest]) {
            path.add(farthest);
        }
        //and reverse
        for (int i = 0, j = path.size() - 1; i < j; i++, j--) {
            int tmp = path.get(i);
            path.set(i, path.get(j));
            path.set(j, tmp);
        }
        return path;
    }

    private void printPath(ArrayList<Integer> path) {
        for (int i = 0; i < path.size(); i++) {
            System.out.print(" " + path.get(i));
        }
        System.out.println("\t length = " + pathsSS.d[path.get(path.size() - 1)]);
    }

    private void error(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Something went wrong!", JOptionPane.QUESTION_MESSAGE);
    }

    public static void main(String[] args) {
        // Run the application
        SwingUtilities.invokeLater(() -> new SwingGeneralGUI());
    }
}
