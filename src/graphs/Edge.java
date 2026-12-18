package graphs;

import java.util.HashSet;
import java.util.Objects;

/**
 * Undirected edge in a weighted graph (see equals method)
 *
 * @author jstar
 */
public class Edge implements EdgeInterface {

    private int vertexA;
    private int vertexB;
    private double weight;
    private String name;

    public Edge(int nA, int nB, double w) {
        vertexA = nA;
        vertexB = nB;
        weight = w;
    }

    /**
     * @return the vertexA
     */
    public int getVertexA() {
        return vertexA;
    }

    /**
     * @param nodeA the vertexA to set
     */
    public void setNodeA(int nodeA) {
        this.vertexA = nodeA;
    }

    /**
     * @return the vertexB
     */
    public int getVertexB() {
        return vertexB;
    }

    /**
     * @param nodeB the vertexB to set
     */
    public void setNodeB(int nodeB) {
        this.vertexB = nodeB;
    }

    /**
     * @return the weight
     */
    public double getWeight() {
        return weight;
    }

    /**
     * @param weight the weight to set
     */
    public void setWeight(double weight) {
        this.weight = weight;
    }

    /**
     * @param name the name to set
     */
    public void setName(String name) {
        this.name = name;
    }

    @Override
    public String toString() {
        return (name == null ? "" : name+" ") + vertexA + "-(" + weight + ")-" + vertexB;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Edge
                && (
                    ((Edge) o).vertexA == vertexA && ((Edge) o).vertexB == vertexB || 
                    ((Edge) o).vertexA == vertexB && ((Edge) o).vertexB == vertexA
                )
                && ((Edge) o).weight == weight;
    }

    @Override
    public int hashCode() {
        return 7 * Integer.min(vertexA,vertexB) + 17 * Integer.max(vertexA,vertexB) + 251 * Objects.hash(weight) + 31 * Objects.hash(name);
    }

    @Override
    public int compareTo(EdgeInterface o) {
        return o.getWeight() > weight ? -1 : (o.getWeight() == weight ? 0 : 1);
    }

    @Override
    public String getName() {
        return name;
    }
    
    public static void main(String[] args) {
        Edge e1 = new Edge( 1, 2, 0.0 );
        Edge e2 = new Edge( 2, 1, 0.0 );
        System.out.println( e1 + " " + e1.equals(e2) + " " + e2);
        System.out.println( e1 + " ->" + e1.hashCode() + " " + e2+ " ->" + e2.hashCode());
        HashSet<Edge> s = new HashSet<>();
        s.add(e1);
        s.add(e2);
        for (Edge e : s) {
            String name = e.getName() != null ? e.getName() : e.getVertexA() + "-" + e.getVertexB();
            System.out.println(name + " " + e.getVertexA() + " " + e.getVertexB() + " " + e.getWeight() + " ");
        }
    }
    

}
