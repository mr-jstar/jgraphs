package graphs;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Random;

/**
 *
 * @author jstar
 */
public class GridGraph extends BasicGraph {

    private int numOfRows;
    private int numOfColumns;
    private static final Random rand = new Random();

    private double minEdgeWeight, maxEdgeWeight;

    public GridGraph() {
        super();
        numOfRows = numOfColumns = 0;
    }

    public GridGraph(int nR, int nC, double wMin, double wMax, double avgEdgesPerNode) {
        super();
        numOfRows = nR;
        numOfColumns = nC;
        nextVertexNo = numOfRows * numOfColumns;
        int nMax = numOfRows * numOfColumns;
        double dW = wMax - wMin;
        System.out.printf( "[ col , row ] number\n");
        for (int r = 0; r < numOfRows; r++) {
            for (int c = 0; c < numOfColumns; c++) {
                int nn = r * numOfColumns + c;
                connectLists.put(nn, new HashSet<>());
                System.out.printf("[%5d,%5d] %6d\n",r,c,nn);
            }
        }
        System.out.printf("Edges:\n");
        for (int c = 0; c < numOfRows; c++) {
            for (int r = 1; r < numOfColumns; r++) {
                int n2 = c * numOfColumns + r;
                int n1 = n2 - 1;
                HashSet<Edge> l1 = connectLists.get(n1);
                HashSet<Edge> l2 = connectLists.get(n2);
                double w12 = wMin + dW * rand.nextDouble();
                if (rand.nextDouble() < avgEdgesPerNode / 4) {
                    l1.add(new Edge(n1, n2, w12));
                    l2.add(new Edge(n2, n1, w12));
                    System.out.printf( "%5d - %5d  %.3g\n", n1, n2, w12 );
                }
            }
        }
        for (int c = 1; c < numOfRows; c++) {
            for (int r = 0; r < numOfColumns; r++) {
                int n2 = c * numOfColumns + r;
                int n1 = n2 - numOfColumns;
                HashSet<Edge> l1 = connectLists.get(n1);
                HashSet<Edge> l2 = connectLists.get(n2);
                double w12 = wMin + dW * rand.nextDouble();
                if (rand.nextDouble() < avgEdgesPerNode / 4) {
                    l1.add(new Edge(n1, n2, w12));
                    l2.add(new Edge(n2, n1, w12));
                    System.out.printf( "%5d - %5d  %.3g\n", n1, n2, w12 );
                }
            }
        }
        updateEdgesWeights();
    }

    public GridGraph(int nC, int nR, Graph toCopy ) {
        super();
        numOfRows = nC;
        numOfColumns = nR;
        nextVertexNo = numOfRows * numOfColumns;
        int nMax = numOfRows * numOfColumns;
        for (int c = 0; c < numOfRows; c++) {
            for (int r = 0; r < numOfColumns; r++) {
                int nn = c * numOfColumns + r;
                connectLists.put(nn, new HashSet<>(toCopy.getConnectionsList(nn)));
            }
        }
    }

    public GridGraph(int nR, int nC, HashMap<Integer, HashSet<Edge>> connectLists ) {
        super();
        numOfRows = nR;
        numOfColumns = nC;
        nextVertexNo = numOfRows * numOfColumns;
        int nMax = numOfRows * numOfColumns;
        this.connectLists = connectLists;
        updateEdgesWeights();
    }

    /**
     * @return the node number given row and column
     */
    public int nodeNum(int r, int c) {
        return r * numOfColumns + c;
    }

    /**
     * @return the row number given node number
     */
    public int row(int n) {
        return n / numOfColumns;
    }

    /**
     * @return the column number given node number
     */
    public int col(int n) {
        return n % numOfColumns;
    }

    /**
     * @return the number of Nodes
     */
    @Override
    public int getNumVertices() {
        return numOfRows * numOfColumns;
    }

    /**
     * @return the label of given node
     */
    @Override
    public String getVertexLabel(int n) {
        if (n >= 0 && n < numOfRows * numOfColumns) {
            return "" + n;
        } else {
            return null;
        }
    }

    /**
     * @return the numOfRows
     */
    public int getNumColumns() {
        return numOfColumns;
    }

    /**
     * @return the numOfColumns
     */
    public int getNumRows() {
        return numOfRows;
    }

    @Override
    public String toString() {
        String s = new String(""+ numOfRows + ' ' + numOfColumns +'\n');
        for (Integer i : connectLists.keySet()) {
            s += "\n\t" + i + ":";
            for (Edge e : connectLists.get(i)) {
                s += " " + e;
            }
        }
        return s;
    }

}
