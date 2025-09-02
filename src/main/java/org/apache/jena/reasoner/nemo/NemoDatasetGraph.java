package org.apache.jena.reasoner.nemo;

import org.apache.jena.graph.Graph;
import org.apache.jena.graph.Node;
import org.apache.jena.graph.Triple;
import org.apache.jena.sparql.core.DatasetGraph;
import org.apache.jena.sparql.core.DatasetGraphWrapper;
import org.apache.jena.sparql.core.Quad;
import org.apache.jena.sparql.core.mem.DatasetGraphInMemory;
import org.apache.jena.util.iterator.ExtendedIterator;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * A DatasetGraph wrapper that ensures all add operations go through NemoInfGraph
 * to trigger reasoning.
 */
public class NemoDatasetGraph extends DatasetGraphWrapper {
    
    private final NemoInfGraph nemoInfGraph;
    
    public NemoDatasetGraph(NemoInfGraph nemoInfGraph) {
        super(new DatasetGraphInMemory());
        this.nemoInfGraph = nemoInfGraph;
    }
    
    @Override
    public void add(Quad quad) {
        System.out.println("🎯 NemoDatasetGraph.add(Quad) called: " + quad);
        
        if (quad.getGraph() == null || Quad.isDefaultGraph(quad.getGraph())) {
            // For default graph, use our NemoInfGraph
            Triple triple = quad.asTriple();
            System.out.println("🎯 Routing default graph quad through NemoInfGraph.add(): " + triple);
            nemoInfGraph.add(triple);
        } else {
            // For named graphs, delegate to base
            System.out.println("🎯 Routing named graph quad through super.add()");
            super.add(quad);
        }
    }
    
    @Override
    public void add(Node g, Node s, Node p, Node o) {
        System.out.println("🎯 NemoDatasetGraph.add(Node, Node, Node, Node) called: g=" + g + ", s=" + s + ", p=" + p + ", o=" + o);
        
        if (g == null || Quad.isDefaultGraph(g)) {
            // For default graph, use our NemoInfGraph
            Triple triple = Triple.create(s, p, o);
            nemoInfGraph.add(triple);
        } else {
            // For named graphs, delegate to base
            super.add(g, s, p, o);
        }
    }
    
    @Override
    public Graph getDefaultGraph() {
        // Return our NemoInfGraph as the default graph
        System.out.println("🎯 NemoDatasetGraph.getDefaultGraph() called - returning NemoInfGraph");
        return nemoInfGraph;
    }
    
    @Override
    public Graph getGraph(Node graphNode) {
        if (graphNode == null || Quad.isDefaultGraph(graphNode)) {
            // Return our NemoInfGraph for default graph
            return nemoInfGraph;
        } else {
            // For named graphs, delegate to base
            return super.getGraph(graphNode);
        }
    }
    
    @Override
    public void addGraph(Node graphName, Graph graph) {
        System.out.println("🎯 NemoDatasetGraph.addGraph() called with graph: " + graphName);
        System.out.println("🎯 Graph size: " + graph.size());
        
        if (graphName == null || Quad.isDefaultGraph(graphName)) {
            // For default graph, add all triples through our NemoInfGraph in batch
            ExtendedIterator<Triple> triples = graph.find();
            try {
                System.out.println("🎯 Using batch processing for " + graph.size() + " triples");
                // Use batch processing for better incremental reasoning
                nemoInfGraph.addTriples(triples);
            } finally {
                triples.close();
            }
        } else {
            // For named graphs, delegate to base
            System.out.println("🎯 Delegating to base for named graph: " + graphName);
            super.addGraph(graphName, graph);
        }
    }
    
    @Override
    public void delete(Quad quad) {
        System.out.println("🎯 NemoDatasetGraph.delete(Quad) called: " + quad);
        
        if (quad.getGraph() == null || Quad.isDefaultGraph(quad.getGraph())) {
            // For default graph, use our NemoInfGraph
            Triple triple = quad.asTriple();
            nemoInfGraph.delete(triple);
        } else {
            // For named graphs, delegate to base
            super.delete(quad);
        }
    }
    
    @Override
    public void delete(Node g, Node s, Node p, Node o) {
        System.out.println("🎯 NemoDatasetGraph.delete(Node, Node, Node, Node) called: g=" + g + ", s=" + s + ", p=" + p + ", o=" + o);
        
        if (g == null || Quad.isDefaultGraph(g)) {
            // For default graph, use our NemoInfGraph
            Triple triple = Triple.create(s, p, o);
            nemoInfGraph.delete(triple);
        } else {
            // For named graphs, delegate to base
            super.delete(g, s, p, o);
        }
    }
    
    @Override
    public void deleteAny(Node g, Node s, Node p, Node o) {
        System.out.println("🎯 NemoDatasetGraph.deleteAny(Node, Node, Node, Node) called: g=" + g + ", s=" + s + ", p=" + p + ", o=" + o);
        
        if (g == null || Quad.isDefaultGraph(g)) {
            // For default graph, use our NemoInfGraph
            Triple triple = Triple.create(s, p, o);
            nemoInfGraph.delete(triple);
        } else {
            // For named graphs, delegate to base
            super.deleteAny(g, s, p, o);
        }
    }
    
    @Override
    public void removeGraph(Node graphName) {
        System.out.println("🎯 NemoDatasetGraph.removeGraph(Node) called: " + graphName);
        
        if (graphName == null || Quad.isDefaultGraph(graphName)) {
            // For default graph, clear our NemoInfGraph
            nemoInfGraph.clear();
        } else {
            // For named graphs, delegate to base
            super.removeGraph(graphName);
        }
    }
    
    @Override
    public Iterator<Quad> find() {
        System.out.println("🎯 NemoDatasetGraph.find() called");
        // Return all quads from our NemoInfGraph
        ExtendedIterator<Triple> triples = nemoInfGraph.find();
        List<Quad> quads = new ArrayList<>();
        try {
            while (triples.hasNext()) {
                Triple triple = triples.next();
                quads.add(Quad.create(Quad.defaultGraphIRI, triple));
            }
        } finally {
            triples.close();
        }
        return quads.iterator();
    }
    
    @Override
    public Iterator<Quad> find(Quad quad) {
        System.out.println("🎯 NemoDatasetGraph.find(Quad) called: " + quad);
        
        if (quad.getGraph() == null || Quad.isDefaultGraph(quad.getGraph())) {
            // For default graph, use our NemoInfGraph
            Triple triple = quad.asTriple();
            ExtendedIterator<Triple> triples = nemoInfGraph.find(triple);
            List<Quad> quads = new ArrayList<>();
            try {
                while (triples.hasNext()) {
                    Triple foundTriple = triples.next();
                    quads.add(Quad.create(Quad.defaultGraphIRI, foundTriple));
                }
            } finally {
                triples.close();
            }
            return quads.iterator();
        } else {
            // For named graphs, delegate to base
            return super.find(quad);
        }
    }
    
    @Override
    public Iterator<Quad> find(Node g, Node s, Node p, Node o) {
        System.out.println("🎯 NemoDatasetGraph.find(Node, Node, Node, Node) called: g=" + g + ", s=" + s + ", p=" + p + ", o=" + o);
        
        if (g == null || Quad.isDefaultGraph(g)) {
            // For default graph, use our NemoInfGraph
            Triple triple = Triple.create(s, p, o);
            ExtendedIterator<Triple> triples = nemoInfGraph.find(triple);
            List<Quad> quads = new ArrayList<>();
            try {
                while (triples.hasNext()) {
                    Triple foundTriple = triples.next();
                    quads.add(Quad.create(Quad.defaultGraphIRI, foundTriple));
                }
            } finally {
                triples.close();
            }
            return quads.iterator();
        } else {
            // For named graphs, delegate to base
            return super.find(g, s, p, o);
        }
    }
    
    @Override
    public Iterator<Quad> findNG(Node g, Node s, Node p, Node o) {
        System.out.println("🎯 NemoDatasetGraph.findNG(Node, Node, Node, Node) called: g=" + g + ", s=" + s + ", p=" + p + ", o=" + o);
        
        if (g == null || Quad.isDefaultGraph(g)) {
            // For default graph, use our NemoInfGraph
            Triple triple = Triple.create(s, p, o);
            ExtendedIterator<Triple> triples = nemoInfGraph.find(triple);
            List<Quad> quads = new ArrayList<>();
            try {
                while (triples.hasNext()) {
                    Triple foundTriple = triples.next();
                    quads.add(Quad.create(Quad.defaultGraphIRI, foundTriple));
                }
            } finally {
                triples.close();
            }
            return quads.iterator();
        } else {
            // For named graphs, delegate to base
            return super.findNG(g, s, p, o);
        }
    }
    
    @Override
    public boolean contains(Node g, Node s, Node p, Node o) {
        System.out.println("🎯 NemoDatasetGraph.contains(Node, Node, Node, Node) called: g=" + g + ", s=" + s + ", p=" + p + ", o=" + o);
        
        if (g == null || Quad.isDefaultGraph(g)) {
            // For default graph, use our NemoInfGraph
            Triple triple = Triple.create(s, p, o);
            return nemoInfGraph.contains(triple);
        } else {
            // For named graphs, delegate to base
            return super.contains(g, s, p, o);
        }
    }
    
    @Override
    public boolean contains(Quad quad) {
        System.out.println("🎯 NemoDatasetGraph.contains(Quad) called: " + quad);
        
        if (quad.getGraph() == null || Quad.isDefaultGraph(quad.getGraph())) {
            // For default graph, use our NemoInfGraph
            Triple triple = quad.asTriple();
            return nemoInfGraph.contains(triple);
        } else {
            // For named graphs, delegate to base
            return super.contains(quad);
        }
    }
    
    @Override
    public boolean isEmpty() {
        System.out.println("🎯 NemoDatasetGraph.isEmpty() called");
        return nemoInfGraph.isEmpty();
    }
    
    @Override
    public long size() {
        System.out.println("🎯 NemoDatasetGraph.size() called");
        return nemoInfGraph.size();
    }
    
    @Override
    public void clear() {
        System.out.println("🎯 NemoDatasetGraph.clear() called");
        nemoInfGraph.clear();
    }
    
    @Override
    public void addAll(DatasetGraph src) {
        System.out.println("🎯 NemoDatasetGraph.addAll() called");
        // Add all quads from the source dataset
        Iterator<Quad> quads = src.find();
        while (quads.hasNext()) {
            Quad quad = quads.next();
            add(quad);
        }
    }
    
    // Transaction methods - these are crucial for Fuseki UPDATE operations
    @Override
    public void begin() {
        System.out.println("🎯 NemoDatasetGraph.begin() called");
        super.begin();
    }
    
    @Override
    public void begin(org.apache.jena.query.ReadWrite readWrite) {
        System.out.println("🎯 NemoDatasetGraph.begin(ReadWrite) called: " + readWrite);
        super.begin(readWrite);
    }
    
    @Override
    public void commit() {
        System.out.println("🎯 NemoDatasetGraph.commit() called");
        super.commit();
    }
    
    @Override
    public void abort() {
        System.out.println("🎯 NemoDatasetGraph.abort() called");
        super.abort();
    }
    
    @Override
    public void end() {
        System.out.println("🎯 NemoDatasetGraph.end() called");
        super.end();
    }
    
    @Override
    public boolean isInTransaction() {
        boolean inTransaction = super.isInTransaction();
        System.out.println("🎯 NemoDatasetGraph.isInTransaction() called: " + inTransaction);
        return inTransaction;
    }
}
