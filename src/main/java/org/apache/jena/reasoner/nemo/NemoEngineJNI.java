package org.apache.jena.reasoner.nemo;

import java.util.ArrayList;
import java.util.List;
import java.util.Iterator;

import org.apache.jena.graph.Node;
import org.apache.jena.graph.NodeFactory;
import org.apache.jena.graph.Triple;
import org.apache.jena.util.iterator.ExtendedIterator;
import org.apache.jena.util.iterator.WrappedIterator;

/**
 * JNI interface to the Nemo reasoning engine.
 * This class provides the bridge between Java and the Rust-based Nemo reasoner.
 */
public class NemoEngineJNI {
    
    static {
        try {
            // Try to load from the current working directory first
            String libraryPath = System.getProperty("java.library.path");
            if (libraryPath != null && !libraryPath.isEmpty()) {
                // Try to load from java.library.path
                System.loadLibrary("nemo_jni");
            } else {
                // Try to load from current directory
                System.load("./libnemo_jni.so");
            }
        } catch (UnsatisfiedLinkError e) {
            // Try alternative paths
            try {
                String currentDir = System.getProperty("user.dir");
                System.load(currentDir + "/target/classes/libnemo_jni.so");
            } catch (UnsatisfiedLinkError e2) {
                try {
                    String currentDir = System.getProperty("user.dir");
                    System.load(currentDir + "/../nemo/target/release/libnemo_jni.so");
                } catch (UnsatisfiedLinkError e3) {
                    throw new RuntimeException("Failed to load nemo_jni native library from any location", e3);
                }
            }
        }
    }
    
    private long enginePtr;
    private boolean isReasoned = false;
    
    /**
     * Load a Nemo program from a rule string.
     * @param rules The Nemo rules as a string
     * @throws RuntimeException if the program cannot be loaded
     */
    public NemoEngineJNI(String rules) {
        this.enginePtr = loadProgram(rules);
        if (this.enginePtr == 0) {
            throw new RuntimeException("Failed to initialize Nemo engine");
        }
    }
    
    /**
     * Execute reasoning on the loaded program.
     * @return true if reasoning succeeded, false otherwise
     */
    public boolean executeReasoning() {
        boolean success = executeReasoning(enginePtr);
        if (success) {
            isReasoned = true;
        }
        return success;
    }
    
    /**
     * Query for all facts of a given predicate.
     * @param predicate The predicate name to query
     * @return Iterator over matching triples
     */
    public ExtendedIterator<Triple> queryPredicate(String predicate) {
        String[][] results = queryTriples(enginePtr, predicate);
        List<Triple> triples = new ArrayList<>();
        
        if (results != null) {
            for (String[] row : results) {
                if (row.length >= 3) {
                    Node subject = stringToNode(row[0]);
                    Node pred = stringToNode(row[1]);
                    Node object = stringToNode(row[2]);
                    triples.add(Triple.create(subject, pred, object));
                } else if (row.length == 2) {
                    // Binary predicate
                    Node subject = stringToNode(row[0]);
                    Node pred = NemoDataConverter.createPredicateNode(predicate);
                    Node object = stringToNode(row[1]);
                    triples.add(Triple.create(subject, pred, object));
                } else if (row.length == 1) {
                    // Unary predicate
                    Node subject = stringToNode(row[0]);
                    Node pred = NemoDataConverter.createPredicateNode(predicate);
                    Node object = NodeFactory.createURI("http://nemo.org/true");
                    triples.add(Triple.create(subject, pred, object));
                }
            }
        }
        
        return WrappedIterator.create(triples.iterator());
    }
    
    /**
     * Find triples matching a pattern.
     * @param pattern The triple pattern to match
     * @return Iterator over matching triples
     */
    public ExtendedIterator<Triple> findTriples(Triple pattern) {
        // For now, we'll query all predicates and filter
        // In a full implementation, you'd want to optimize this based on the pattern
        String[] outputPredicates = getOutputPredicates(enginePtr);
        List<Triple> allTriples = new ArrayList<>();
        
        if (outputPredicates != null) {
            for (String predicate : outputPredicates) {
                ExtendedIterator<Triple> predicateTriples = queryPredicate(predicate);
                while (predicateTriples.hasNext()) {
                    Triple triple = predicateTriples.next();
                    if (matchesPattern(triple, pattern)) {
                        allTriples.add(triple);
                    }
                }
            }
        }
        
        return WrappedIterator.create(allTriples.iterator());
    }
    
    /**
     * Add a fact to the knowledge base.
     * @param predicate The predicate name
     * @param terms The terms of the fact
     * @return true if the fact was added successfully
     */
    public boolean addFact(String predicate, String[] terms) {
        return addFact(enginePtr, predicate, terms);
    }
    
    /**
     * Get the output predicates from the program.
     * @return Array of output predicate names
     */
    public String[] getOutputPredicates() {
        return getOutputPredicates(enginePtr);
    }
    
    /**
     * Check if reasoning has been executed.
     * @return true if reasoning has been executed
     */
    public boolean isReasoned() {
        return isReasoned;
    }
    
    /**
     * Free the native resources.
     */
    public void dispose() {
        if (enginePtr != 0) {
            freeEngine(enginePtr);
            enginePtr = 0;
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
    
    // Private helper methods
    
    private boolean matchesPattern(Triple triple, Triple pattern) {
        return (pattern.getSubject().isVariable() || pattern.getSubject().equals(triple.getSubject())) &&
               (pattern.getPredicate().isVariable() || pattern.getPredicate().equals(triple.getPredicate())) &&
               (pattern.getObject().isVariable() || pattern.getObject().equals(triple.getObject()));
    }
    
    private Node stringToNode(String value) {
        // Use the NemoDataConverter for consistent conversion
        return NemoDataConverter.nemoTermToNode(value);
    }
    
    // Native method declarations
    
    private native long loadProgram(String rules);
    private native boolean executeReasoning(long enginePtr);
    private native String[][] queryTriples(long enginePtr, String predicate);
    private native boolean addFact(long enginePtr, String predicate, String[] terms);
    private native void freeEngine(long enginePtr);
    private native String[] getOutputPredicates(long enginePtr);
}