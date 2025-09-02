package org.apache.jena.reasoner.nemo;

import org.apache.jena.graph.Graph;
import org.apache.jena.graph.Node;
import org.apache.jena.graph.Triple;
import org.apache.jena.query.Dataset;
import org.apache.jena.query.DatasetFactory;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.ModelFactory;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.rdf.model.Statement;
import org.apache.jena.rdf.model.StmtIterator;
import org.apache.jena.sparql.core.DatasetGraph;
import org.apache.jena.sparql.core.DatasetGraphWrapper;
import org.apache.jena.sparql.core.Quad;
import org.apache.jena.util.iterator.ExtendedIterator;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Custom DatasetGraph that ensures both queries and updates work with incremental reasoning.
 * This wraps an inference model and ensures all updates go through the NemoInfGraph.add() method.
 */
public class IncrementalReasoningDatasetGraph extends DatasetGraphWrapper {
    
    private final NemoInfGraph nemoInfGraph;
    private final Model inferenceModel;
    private final String dataFile;
    private final String rulesFile;
    private final List<Quad> baseTriples;
    private final List<Quad> inferredTriples;
    
    public IncrementalReasoningDatasetGraph(String dataFile, String rulesFile) {
        super(DatasetFactory.create().asDatasetGraph());
        this.dataFile = dataFile;
        this.rulesFile = rulesFile;
        this.baseTriples = new ArrayList<>();
        this.inferredTriples = new ArrayList<>();
        
        // Load the base data
        Model baseModel = ModelFactory.createDefaultModel();
        try (InputStream in = new FileInputStream(dataFile)) {
            baseModel.read(in, null, "TURTLE");
        } catch (IOException e) {
            throw new RuntimeException("Failed to load data file: " + dataFile, e);
        }
        
        // Create the NemoInfGraph
        String rulesText;
        try {
            rulesText = Files.readString(Paths.get(rulesFile));
        } catch (IOException e) {
            throw new RuntimeException("Failed to load rules file: " + rulesFile, e);
        }
        
        Model configModel = ModelFactory.createDefaultModel();
        Resource config = configModel.createResource();
        config.addProperty(NemoReasonerFactory.RULES_TEXT, rulesText);
        
        NemoReasoner reasoner = new NemoReasoner(NemoReasonerFactory.theInstance(), config);
        this.nemoInfGraph = new NemoInfGraph(baseModel.getGraph(), reasoner);
        this.inferenceModel = ModelFactory.createModelForGraph(this.nemoInfGraph);
        
        // Store base triples in the dataset for SPARQL access
        System.out.println("🔧 Storing base triples in dataset for SPARQL access...");
        StmtIterator baseTriples = baseModel.listStatements();
        while (baseTriples.hasNext()) {
            Statement stmt = baseTriples.next();
            Quad quad = Quad.create(Quad.defaultGraphIRI, stmt.asTriple());
            this.baseTriples.add(quad);
        }
        System.out.println("✅ Stored " + this.baseTriples.size() + " base triples in dataset");
        
        // Ensure the NemoInfGraph is prepared (reasoning executed)
        System.out.println("🔧 Preparing NemoInfGraph (executing reasoning)...");
        nemoInfGraph.prepare();
        
        // Store inferred triples from the NemoInfGraph
        System.out.println("🔧 Loading inferred triples from NemoInfGraph...");
        loadInferredTriplesFromNemoInfGraph();
    }
    
    private void loadInferredTriplesFromNemoInfGraph() {
        // Force reasoning to execute
        nemoInfGraph.prepare();
        
        // Query for all triples in the inference graph
        ExtendedIterator<Triple> allTriples = nemoInfGraph.find(Node.ANY, Node.ANY, Node.ANY);
        int count = 0;
        try {
            while (allTriples.hasNext()) {
                Triple triple = allTriples.next();
                Quad quad = Quad.create(Quad.defaultGraphIRI, triple);
                inferredTriples.add(quad);
                count++;
            }
        } finally {
            allTriples.close();
        }
        System.out.println("✅ Stored " + count + " inferred triples in dataset");
    }
    
    @Override
    public Graph getDefaultGraph() {
        // Create a union graph that contains both base and inferred triples
        System.out.println("🎯 IncrementalReasoningDatasetGraph.getDefaultGraph() called");
        
        // Ensure reasoning is prepared
        nemoInfGraph.prepare();
        System.out.println("🔧 NemoInfGraph prepared");
        
        // Create a simple graph with all triples
        Model unionModel = ModelFactory.createDefaultModel();
        
        // Add all base triples
        System.out.println("🔧 Adding base triples to union graph...");
        for (Quad quad : baseTriples) {
            unionModel.getGraph().add(quad.asTriple());
        }
        
        // Add all inferred triples
        System.out.println("🔧 Adding inferred triples to union graph...");
        for (Quad quad : inferredTriples) {
            unionModel.getGraph().add(quad.asTriple());
        }
        
        System.out.println("🎯 Created union graph with " + unionModel.size() + " total triples for SPARQL");
        return unionModel.getGraph();
    }
    
    @Override
    public Graph getGraph(Node graphNode) {
        if (graphNode == null || Quad.isDefaultGraph(graphNode)) {
            // Return the inference model's graph for default graph
            return nemoInfGraph;
        } else {
            // For named graphs, delegate to base
            return super.getGraph(graphNode);
        }
    }
    
    @Override
    public void add(Quad quad) {
        System.out.println("🎯 IncrementalReasoningDatasetGraph.add(Quad) called: " + quad);
        
        if (quad.getGraph() == null || Quad.isDefaultGraph(quad.getGraph())) {
            // For default graph, route through NemoInfGraph for incremental reasoning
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
        System.out.println("🎯 IncrementalReasoningDatasetGraph.add(Node, Node, Node, Node) called: g=" + g + ", s=" + s + ", p=" + p + ", o=" + o);
        
        if (g == null || Quad.isDefaultGraph(g)) {
            // For default graph, route through NemoInfGraph for incremental reasoning
            Triple triple = Triple.create(s, p, o);
            System.out.println("🎯 Routing default graph triple through NemoInfGraph.add(): " + triple);
            nemoInfGraph.add(triple);
        } else {
            // For named graphs, delegate to base
            super.add(g, s, p, o);
        }
    }
    
    @Override
    public void delete(Quad quad) {
        System.out.println("🎯 IncrementalReasoningDatasetGraph.delete(Quad) called: " + quad);
        
        if (quad.getGraph() == null || Quad.isDefaultGraph(quad.getGraph())) {
            // For default graph, use NemoInfGraph
            Triple triple = quad.asTriple();
            nemoInfGraph.delete(triple);
        } else {
            // For named graphs, delegate to base
            super.delete(quad);
        }
    }
    
    @Override
    public void delete(Node g, Node s, Node p, Node o) {
        System.out.println("🎯 IncrementalReasoningDatasetGraph.delete(Node, Node, Node, Node) called: g=" + g + ", s=" + s + ", p=" + p + ", o=" + o);
        
        if (g == null || Quad.isDefaultGraph(g)) {
            // For default graph, use NemoInfGraph
            Triple triple = Triple.create(s, p, o);
            nemoInfGraph.delete(triple);
        } else {
            // For named graphs, delegate to base
            super.delete(g, s, p, o);
        }
    }
    
    @Override
    public void addGraph(Node graphName, Graph graph) {
        System.out.println("🎯 IncrementalReasoningDatasetGraph.addGraph() called with graph: " + graphName);
        
        if (graphName == null || Quad.isDefaultGraph(graphName)) {
            // For default graph, add all triples through NemoInfGraph in batch
            ExtendedIterator<Triple> triples = graph.find();
            try {
                System.out.println("🎯 Using batch processing for " + graph.size() + " triples");
                nemoInfGraph.addTriples(triples);
            } finally {
                triples.close();
            }
        } else {
            // For named graphs, delegate to base
            super.addGraph(graphName, graph);
        }
    }
    
    @Override
    public void removeGraph(Node graphName) {
        System.out.println("🎯 IncrementalReasoningDatasetGraph.removeGraph() called: " + graphName);
        
        if (graphName == null || Quad.isDefaultGraph(graphName)) {
            // For default graph, clear NemoInfGraph
            nemoInfGraph.clear();
        } else {
            // For named graphs, delegate to base
            super.removeGraph(graphName);
        }
    }
    
    @Override
    public Iterator<Quad> find() {
        System.out.println("🎯 IncrementalReasoningDatasetGraph.find() called");
        // Return all quads from NemoInfGraph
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
        System.out.println("🎯 IncrementalReasoningDatasetGraph.find(Quad) called: " + quad);
        
        if (quad.getGraph() == null || Quad.isDefaultGraph(quad.getGraph())) {
            // For default graph queries, directly call graphBaseFind to force inference
            System.out.println("🔄 Directly calling nemoInfGraph.graphBaseFind for pattern: " + quad.asTriple());
            
            // Force reasoning to be executed first
            System.out.println("🔧 Preparing NemoInfGraph before query...");
            nemoInfGraph.prepare();
            
            // Call graphBaseFind directly using reflection to access the protected method
            try {
                java.lang.reflect.Method graphBaseFindMethod = nemoInfGraph.getClass().getDeclaredMethod("graphBaseFind", Triple.class);
                graphBaseFindMethod.setAccessible(true);
                ExtendedIterator<Triple> triples = (ExtendedIterator<Triple>) graphBaseFindMethod.invoke(nemoInfGraph, quad.asTriple());
                
                List<Quad> results = new ArrayList<>();
                try {
                    while (triples.hasNext()) {
                        Triple triple = triples.next();
                        Quad resultQuad = Quad.create(Quad.defaultGraphIRI, triple);
                        results.add(resultQuad);
                        System.out.println("🎯 Found result: " + resultQuad);
                    }
                } finally {
                    triples.close();
                }
                
                System.out.println("🎯 Returning " + results.size() + " quads from IncrementalReasoningDatasetGraph via direct graphBaseFind");
                return results.iterator();
            } catch (Exception e) {
                System.err.println("❌ Failed to call graphBaseFind: " + e.getMessage());
                e.printStackTrace();
                return super.find(quad);
            }
        } else {
            // For named graphs, use the parent implementation
            return super.find(quad);
        }
    }
    
    @Override
    public Iterator<Quad> find(Node g, Node s, Node p, Node o) {
        System.out.println("🎯 IncrementalReasoningDatasetGraph.find(Node, Node, Node, Node) called: g=" + g + ", s=" + s + ", p=" + p + ", o=" + o);
        
        Quad pattern = Quad.create(g, s, p, o);
        return find(pattern);
    }
    
    private boolean matchesPattern(Quad quad, Quad pattern) {
        return (pattern.getGraph() == null || pattern.getGraph().equals(quad.getGraph())) &&
               (pattern.getSubject() == null || pattern.getSubject().equals(quad.getSubject())) &&
               (pattern.getPredicate() == null || pattern.getPredicate().equals(quad.getPredicate())) &&
               (pattern.getObject() == null || pattern.getObject().equals(quad.getObject()));
    }
    
    @Override
    public boolean contains(Quad quad) {
        if (quad.getGraph() == null || Quad.isDefaultGraph(quad.getGraph())) {
            // For default graph, use NemoInfGraph
            return nemoInfGraph.contains(quad.asTriple());
        } else {
            // For named graphs, delegate to base
            return super.contains(quad);
        }
    }
    
    @Override
    public boolean contains(Node g, Node s, Node p, Node o) {
        if (g == null || Quad.isDefaultGraph(g)) {
            // For default graph, use NemoInfGraph
            return nemoInfGraph.contains(Triple.create(s, p, o));
        } else {
            // For named graphs, delegate to base
            return super.contains(g, s, p, o);
        }
    }
    
    @Override
    public long size() {
        // Return size of NemoInfGraph for default graph
        return nemoInfGraph.size();
    }
    
    @Override
    public boolean isEmpty() {
        // Return isEmpty of NemoInfGraph for default graph
        return nemoInfGraph.isEmpty();
    }
}
