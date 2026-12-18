package swinggui;

import graphs.Graph;
import java.awt.Point;

/**
 *
 * @author jstar
 */
public interface GraphView {
    public Graph getGraph();
    public void recalculateVertexCoordinates(int width, int height, int nodeSize, int leftSep, int topSep);
    public int getVertexNum(int x, int y);
    public Point getVertexPosition( int nodeNum );
    public int getVertexImageSize();
}
