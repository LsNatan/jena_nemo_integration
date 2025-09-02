package org.apache.jena.reasoner.nemo;

import java.util.*;

import org.apache.jena.graph.*;
import org.apache.jena.reasoner.*;
import org.apache.jena.util.iterator.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Inference graph implementation that wraps the Nemo reasoning engine.
 * This class provides transparent access to both base facts and inferred facts
 * through the standard Jena Graph interface.
 */
public class NemoInfGraph extends BaseInfGraph {
    
    private static final Logger logger = LoggerFactory.getLogger(NemoInfGraph.class);
    
    /** The Nemo engine JNI wrapper */
    private NemoEngineJNI nemoEngine;
    
    /** The Nemo reasoner that created this graph */
    private NemoReasoner nemoReasoner;
    
    /** Cache of inferred triples */
    private Set<Triple> inferredTriples;
    
    /** Flag indicating if reasoning has been performed */
    private boolean hasReasoned = false;
    
    /**
     * Constructor
     * @param data the base data graph
     * @param reasoner the Nemo reasoner
     */
    public NemoInfGraph(Graph data, NemoReasoner reasoner) {
        super(data, reasoner);
        this.nemoReasoner = reasoner;
        this.inferredTriples = new HashSet<>();
        
        try {
            initializeNemoEngine();
            loadBaseDataIntoNemo(data);
        } catch (Exception e) {
            logger.error("Failed to initialize Nemo engine", e);
            throw new ReasonerException("Failed to initialize Nemo engine", e);
        }
    }
    
    /**
     * Initialize the Nemo engine with the rules from the reasoner
     */
    private void initializeNemoEngine() {
        String rules = nemoReasoner.getRulesText();
        if (rules == null || rules.trim().isEmpty()) {
            // Use default RDFS rules if none provided
            rules = NemoDataConverter.generateBasicRDFSRules();
        }
        
        logger.debug("Initializing Nemo engine with rules: {}", rules);
        nemoEngine = new NemoEngineJNI(rules);
        
        // Analyze the data to determine the appropriate namespace for predicates
        analyzeDataNamespace();
    }
    
    /**
     * Analyze the data to determine the appropriate namespace for predicates
     */
    private void analyzeDataNamespace() {
        if (fdata != null) {
            String namespace = NemoDataConverter.analyzePredicateNamespace(fdata.getGraph());
            logger.debug("Analyzed data namespace: {}", namespace);
        }
    }
    
    /**
     * Load base data from the Jena graph into the Nemo engine
     */
    private void loadBaseDataIntoNemo(Graph data) {
        if (data == null) return;
        
        logger.debug("Loading base data into Nemo engine");
        
        // Convert Jena triples to Nemo facts and build a complete program
        StringBuilder programBuilder = new StringBuilder();
        
        // Parse and add export declarations from the rules file
        String reasonerRules = nemoReasoner.getRulesText();
        boolean hasExportDeclarations = false;
        if (reasonerRules != null && !reasonerRules.trim().isEmpty()) {
            // Extract @export declarations from the rules
            String[] lines = reasonerRules.split("\n");
            for (String line : lines) {
                line = line.trim();
                if (line.startsWith("@export")) {
                    programBuilder.append(line).append("\n");
                    hasExportDeclarations = true;
                }
            }
        }
        
        // If no export declarations were found, add RDFS export declarations
        if (!hasExportDeclarations) {
            programBuilder.append("@export type :- csv{}.\n");
            programBuilder.append("@export subClassOf :- csv{}.\n");
            programBuilder.append("@export subPropertyOf :- csv{}.\n");
        }
        programBuilder.append("\n");
        
        // Add base facts
        ExtendedIterator<Triple> baseTriples = data.find();
        int count = 0;
        try {
            while (baseTriples.hasNext()) {
                Triple triple = baseTriples.next();
                String nemoFact = NemoDataConverter.tripleToNemoFact(triple);
                programBuilder.append(nemoFact).append("\n");
                count++;
                logger.debug("Added triple to Nemo: {} -> {}", triple, nemoFact);
            }
        } finally {
            baseTriples.close();
        }
        
        // Add the rules from the reasoner
        String rulesText = nemoReasoner.getRulesText();
        if (rulesText != null && !rulesText.trim().isEmpty()) {
            programBuilder.append("\n% Rules from reasoner\n");
            programBuilder.append(rulesText);
        } else {
            // Fallback to basic RDFS rules
            programBuilder.append("\n% RDFS Rules\n");
            programBuilder.append(NemoDataConverter.generateBasicRDFSRules());
        }
        
        String completeProgram = programBuilder.toString();
        logger.debug("Complete Nemo program:\n{}", completeProgram);
        
        // Reinitialize the engine with the complete program
        nemoEngine.dispose();
        nemoEngine = new NemoEngineJNI(completeProgram);
        
        logger.debug("Loaded {} base triples into Nemo engine", count);
    }
    
    /**
     * Convert a Jena Node to a string representation for Nemo
     */
    private String nodeToString(Node node) {
        if (node.isURI()) {
            return node.getURI();
        } else if (node.isLiteral()) {
            return "\"" + node.getLiteralValue().toString() + "\"";
        } else if (node.isBlank()) {
            return "_:" + node.getBlankNodeLabel();
        } else if (node.isVariable()) {
            return "?" + node.getName();
        } else {
            return node.toString();
        }
    }
    
    @Override
    public void prepare() {
        if (!hasReasoned) {
            logger.debug("Executing Nemo reasoning");
            boolean success = nemoEngine.executeReasoning();
            if (!success) {
                throw new ReasonerException("Nemo reasoning failed");
            }
            
            // Load inferred triples
            loadInferredTriples();
            hasReasoned = true;
        }
    }
    
    /**
     * Load inferred triples from the Nemo engine
     */
    private void loadInferredTriples() {
        logger.debug("Loading inferred triples from Nemo engine");
        
        String[] exportPredicates = nemoEngine.getOutputPredicates();
        logger.debug("Export predicates: {}", exportPredicates != null ? java.util.Arrays.toString(exportPredicates) : "null");
        
        if (exportPredicates != null) {
            for (String predicate : exportPredicates) {
                logger.debug("Querying predicate: {}", predicate);
                ExtendedIterator<Triple> predicateTriples = nemoEngine.queryPredicate(predicate);
                int count = 0;
                try {
                    while (predicateTriples.hasNext()) {
                        Triple triple = predicateTriples.next();
                        inferredTriples.add(triple);
                        count++;
                        logger.debug("Inferred triple: {}", triple);
                    }
                } finally {
                    predicateTriples.close();
                }
                logger.debug("Found {} triples for predicate {}", count, predicate);
            }
        } else {
            logger.warn("No output predicates returned from Nemo engine");
        }
        
        logger.debug("Loaded {} inferred triples", inferredTriples.size());
    }
    
    @Override
    protected ExtendedIterator<Triple> graphBaseFind(Triple pattern) {
        // Ensure reasoning has been performed
        if (!hasReasoned) {
            prepare();
        }
        
        List<Triple> results = new ArrayList<>();
        
        // Find matches in base graph
        org.apache.jena.reasoner.TriplePattern triplePattern = new org.apache.jena.reasoner.TriplePattern(pattern);
        ExtendedIterator<Triple> baseResults = fdata.find(triplePattern);
        try {
            while (baseResults.hasNext()) {
                results.add(baseResults.next());
            }
        } finally {
            baseResults.close();
        }
        
        // Find matches in inferred triples
        for (Triple triple : inferredTriples) {
            if (matchesPattern(triple, pattern)) {
                results.add(triple);
            }
        }
        
        return WrappedIterator.create(results.iterator());
    }
    
    /**
     * Check if a triple matches a pattern
     */
    private boolean matchesPattern(Triple triple, Triple pattern) {
        return (pattern.getSubject().isVariable() || pattern.getSubject().equals(triple.getSubject())) &&
               (pattern.getPredicate().isVariable() || pattern.getPredicate().equals(triple.getPredicate())) &&
               (pattern.getObject().isVariable() || pattern.getObject().equals(triple.getObject()));
    }
    
    @Override
    public void rebind(Graph data) {
        // Clear current state
        inferredTriples.clear();
        hasReasoned = false;
        
        // Reinitialize with new data
        super.rebind(data);
        try {
            nemoEngine.dispose();
            initializeNemoEngine();
            loadBaseDataIntoNemo(data);
        } catch (Exception e) {
            logger.error("Failed to rebind Nemo engine", e);
            throw new ReasonerException("Failed to rebind Nemo engine", e);
        }
    }
    
    @Override
    public void rebind() {
        rebind(fdata.getGraph());
    }
    
    @Override
    public void reset() {
        inferredTriples.clear();
        hasReasoned = false;
    }
    
    @Override
    public Node getGlobalProperty(Node property) {
        // For now, return null - this could be extended to support
        // global queries to the Nemo engine
        return null;
    }
    
    @Override
    public Iterator<Derivation> getDerivation(Triple triple) {
        // Derivation tracking not yet implemented
        return Collections.emptyIterator();
    }
    
    @Override
    public Graph getSchemaGraph() {
        // Return the schema graph if available
        return nemoReasoner.getSchema();
    }
    
    @Override
    public ExtendedIterator<Triple> findWithContinuation(org.apache.jena.reasoner.TriplePattern pattern, org.apache.jena.reasoner.Finder continuation) {
        // Simple implementation - in practice this would integrate with the continuation mechanism
        return graphBaseFind(Triple.create(pattern.getSubject(), pattern.getPredicate(), pattern.getObject()));
    }
    
    /**
     * Add multiple triples to the graph and trigger reasoning
     * @param triples iterator of triples to add
     */
    public void addTriples(ExtendedIterator<Triple> triples) {
        if (triples == null) return;
        
        logger.debug("Adding {} triples to Nemo engine", triples.hasNext() ? "multiple" : "0");
        
        try {
            while (triples.hasNext()) {
                Triple triple = triples.next();
                addTriple(triple);
            }
        } finally {
            triples.close();
        }
        
        // Trigger reasoning after adding triples
        if (hasReasoned) {
            prepare();
        }
    }
    
    /**
     * Add a single triple to the graph and trigger reasoning
     * @param triple the triple to add
     */
    public void addTriple(Triple triple) {
        if (triple == null) return;
        
        logger.debug("Adding triple: {}", triple);
        
        // Add to base graph
        if (fdata != null) {
            fdata.getGraph().add(triple);
        }
        
        // Add to Nemo engine
        if (nemoEngine != null) {
            try {
                // Convert triple to Nemo fact format and extract predicate and terms
                String subject = NemoDataConverter.nodeToNemoTerm(triple.getSubject());
                String predicate = NemoDataConverter.extractPredicateName(triple.getPredicate());
                String object = NemoDataConverter.nodeToNemoTerm(triple.getObject());
                
                String[] terms = {subject, object};
                boolean success = nemoEngine.addFact(predicate, terms);
                
                if (success) {
                    logger.debug("Added fact to Nemo engine: {}({}, {})", predicate, subject, object);
                } else {
                    logger.warn("Failed to add fact to Nemo engine: {}({}, {})", predicate, subject, object);
                }
            } catch (Exception e) {
                logger.error("Failed to add fact to Nemo engine", e);
                throw new ReasonerException("Failed to add fact to Nemo engine", e);
            }
        }
        
        // Mark that reasoning needs to be performed
        hasReasoned = false;
    }
    
    /**
     * Clean up resources
     */
    public void dispose() {
        if (nemoEngine != null) {
            nemoEngine.dispose();
            nemoEngine = null;
        }
    }
    
    @Override
    protected void finalize() throws Throwable {
        try {
            dispose();
        } finally {
            super.finalize();
        }
    }
}
