package swinggui;

import graphs.Graph;
import graphs.GridGraph;
import java.awt.Point;

/**
 *
 * @author jstar
 */
public class GridGraphView implements GraphView {

    final static int MINNODESIZE = 10;

    private final GridGraph graph;
    private final int[][] rc;
    private int leftSep, topSep;
    private int nodeSep;
    private int nodeSize;

    public GridGraphView(GridGraph graph) {
        this.graph = graph;
        rc = new int[graph.getNumVertices()][2];
    }
    
    @Override
    public Graph getGraph() {
        return graph;
    }

    @Override
    public void recalculateVertexCoordinates(int width, int height, int nodeSize, int leftSep, int topSep) {
        System.out.println(width + " x " + height);
        this.topSep = topSep;
        this.leftSep = leftSep;
        int rows = graph.getNumRows();
        int cols = graph.getNumColumns();
        nodeSep = (int) ((height - topSep - nodeSize) / cols);
        if (leftSep + rows * nodeSep + nodeSize > width) {
            nodeSep = (int) ((width - leftSep - nodeSize) / rows);
        }
        if (topSep + cols * nodeSep + nodeSize > height) {
            nodeSep = (int) ((height - topSep - nodeSize) / cols);
        }
        //System.out.println("Node sep: " + nodeSep);
        if (nodeSep < 1) {
            return;
        }
        this.nodeSize = (int) (nodeSep / 5.0);
        this.nodeSize = this.nodeSize < MINNODESIZE ? MINNODESIZE : this.nodeSize;
        System.out.println("Node size: " + this.nodeSize + " " + graph.getNumVertices() + " v, " + rows + " rows");
        for (int n = 0; n < graph.getNumVertices(); n++) {
            rc[n][0] = n % cols;  // column
            rc[n][1] = (rows-1) - n / cols;  // row
            System.out.println(n + "-> c=" + rc[n][0] + " r=" + rc[n][1]);
        }
    }

    @Override
    public Point getVertexPosition(int nodeNum) {
        return new Point(leftSep + rc[nodeNum][0] * nodeSep, topSep + rc[nodeNum][1] * nodeSep);
    }

    @Override
    public int getVertexImageSize() {
        return nodeSize;
    }

    @Override
    public int getVertexNum(int x, int y) {
        int c = (int) ((double)(x - leftSep) / nodeSep);
        int r = (graph.getNumRows()-1) - (int) ((y - topSep) / nodeSep);
        System.out.printf("(%d,%d)->[%d,%d] -> n\n", x, y,c,r,r * graph.getNumColumns() + c);
        return r * graph.getNumColumns() + c;
    }

}
