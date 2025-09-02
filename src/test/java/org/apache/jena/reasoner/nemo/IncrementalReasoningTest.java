package org.apache.jena.reasoner.nemo;

import org.apache.jena.graph.Graph;
import org.apache.jena.graph.Node;
import org.apache.jena.graph.NodeFactory;
import org.apache.jena.graph.Triple;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.ModelFactory;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.reasoner.Reasoner;
import org.apache.jena.reasoner.ReasonerRegistry;
import org.apache.jena.util.iterator.ExtendedIterator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Test class for incremental reasoning functionality.
 * This test verifies that adding new triples properly triggers incremental reasoning
 * and that the inferred triples are correctly updated.
 */
public class IncrementalReasoningTest {
    
    private Model model;
    private NemoReasoner reasoner;
    private NemoInfGraph infGraph;
    
    @BeforeEach
    public void setUp() {
        // Create a base model
        model = ModelFactory.createDefaultModel();
        
        // Create a Nemo reasoner with simple rules
        NemoReasonerFactory factory = NemoReasonerFactory.theInstance();
        Model configModel = ModelFactory.createDefaultModel();
        Resource config = configModel.createResource();
        config.addProperty(NemoReasonerFactory.RULES_TEXT, getTestRules());
        
        reasoner = (NemoReasoner) factory.create(config);
        
        // Create the inference graph
        infGraph = new NemoInfGraph(model.getGraph(), reasoner);
    }
    
    /**
     * Test that adding a single triple triggers incremental reasoning
     */
    @Test
    public void testSingleTripleIncrementalReasoning() {
        System.out.println("=== Testing Single Triple Incremental Reasoning ===");
        
        // Add initial facts
        Resource alice = model.createResource("http://example.org/alice");
        Resource bob = model.createResource("http://example.org/bob");
        Resource hasParent = model.createResource("http://example.org/hasParent");
        
        Triple triple1 = Triple.create(
            alice.asNode(),
            hasParent.asNode(),
            bob.asNode()
        );
        
        // Add the triple and trigger reasoning
        infGraph.add(triple1);
        
        // Query for inferred triples
        Node grandparentPred = NodeFactory.createURI("http://example.org/grandparent");
        ExtendedIterator<Triple> results = infGraph.find(null, grandparentPred, null);
        
        int count = 0;
        while (results.hasNext()) {
            Triple result = results.next();
            System.out.println("Found inferred triple: " + result);
            count++;
        }
        results.close();
        
        System.out.println("Found " + count + " inferred triples");
        
        // Should have no grandparent relationships yet
        assertEquals(0, count, "Should have no grandparent relationships initially");
        
        // Add a new fact that should trigger grandparent inference
        Resource charlie = model.createResource("http://example.org/charlie");
        Triple triple2 = Triple.create(
            bob.asNode(),
            hasParent.asNode(),
            charlie.asNode()
        );
        
        System.out.println("Adding second triple: " + triple2);
        infGraph.add(triple2);
        
        // Query again for grandparent relationships
        results = infGraph.find(null, grandparentPred, null);
        count = 0;
        while (results.hasNext()) {
            Triple result = results.next();
            System.out.println("Found inferred triple after incremental reasoning: " + result);
            count++;
        }
        results.close();
        
        System.out.println("Found " + count + " inferred triples after incremental reasoning");
        
        // Should now have one grandparent relationship: alice -> charlie
        assertTrue(count > 0, "Should have at least one grandparent relationship");
        
        // Verify the specific grandparent relationship
        boolean foundAliceCharlie = false;
        results = infGraph.find(null, grandparentPred, null);
        while (results.hasNext()) {
            Triple result = results.next();
            if (result.getSubject().equals(alice.asNode()) && 
                result.getObject().equals(charlie.asNode())) {
                foundAliceCharlie = true;
                break;
            }
        }
        results.close();
        
        assertTrue(foundAliceCharlie, "Should have alice -> charlie grandparent relationship");
    }
    
    /**
     * Test that adding multiple triples in batch triggers incremental reasoning
     */
    @Test
    public void testBatchTripleIncrementalReasoning() {
        System.out.println("=== Testing Batch Triple Incremental Reasoning ===");
        
        // Add initial facts
        Resource alice = model.createResource("http://example.org/alice");
        Resource bob = model.createResource("http://example.org/bob");
        Resource charlie = model.createResource("http://example.org/charlie");
        Resource david = model.createResource("http://example.org/david");
        Resource hasParent = model.createResource("http://example.org/hasParent");
        
        // Add multiple triples at once
        Triple triple1 = Triple.create(alice.asNode(), hasParent.asNode(), bob.asNode());
        Triple triple2 = Triple.create(bob.asNode(), hasParent.asNode(), charlie.asNode());
        Triple triple3 = Triple.create(charlie.asNode(), hasParent.asNode(), david.asNode());
        
        System.out.println("Adding triples in batch:");
        System.out.println("  " + triple1);
        System.out.println("  " + triple2);
        System.out.println("  " + triple3);
        
        // Add to base graph first
        model.getGraph().add(triple1);
        model.getGraph().add(triple2);
        model.getGraph().add(triple3);
        
        // Add to Nemo engine in batch
        java.util.List<Triple> triples = java.util.Arrays.asList(triple1, triple2, triple3);
        infGraph.addTriples(triples.iterator());
        
        // Query for grandparent relationships
        Node grandparentPred = NodeFactory.createURI("http://example.org/grandparent");
        ExtendedIterator<Triple> results = infGraph.find(null, grandparentPred, null);
        
        int count = 0;
        while (results.hasNext()) {
            Triple result = results.next();
            System.out.println("Found inferred triple: " + result);
            count++;
        }
        results.close();
        
        System.out.println("Found " + count + " grandparent relationships");
        
        // Should have multiple grandparent relationships:
        // alice -> charlie (through bob)
        // bob -> david (through charlie)
        // alice -> david (through bob and charlie)
        assertTrue(count >= 3, "Should have multiple grandparent relationships");
        
        // Verify specific relationships
        boolean foundAliceCharlie = false;
        boolean foundBobDavid = false;
        boolean foundAliceDavid = false;
        
        results = infGraph.find(null, grandparentPred, null);
        while (results.hasNext()) {
            Triple result = results.next();
            if (result.getSubject().equals(alice.asNode()) && 
                result.getObject().equals(charlie.asNode())) {
                foundAliceCharlie = true;
            } else if (result.getSubject().equals(bob.asNode()) && 
                       result.getObject().equals(david.asNode())) {
                foundBobDavid = true;
            } else if (result.getSubject().equals(alice.asNode()) && 
                       result.getObject().equals(david.asNode())) {
                foundAliceDavid = true;
            }
        }
        results.close();
        
        assertTrue(foundAliceCharlie, "Should have alice -> charlie grandparent relationship");
        assertTrue(foundBobDavid, "Should have bob -> david grandparent relationship");
        assertTrue(foundAliceDavid, "Should have alice -> david grandparent relationship");
    }
    
    /**
     * Test that the pending facts count works correctly
     */
    @Test
    public void testPendingFactsCount() {
        System.out.println("=== Testing Pending Facts Count ===");
        
        // Initially should have no pending facts
        long pendingCount = infGraph.getNemoEngine().getPendingFactsCount();
        assertEquals(0, pendingCount, "Should have no pending facts initially");
        
        // Add a fact
        Resource alice = model.createResource("http://example.org/alice");
        Resource bob = model.createResource("http://example.org/bob");
        Resource hasParent = model.createResource("http://example.org/hasParent");
        
        Triple triple = Triple.create(alice.asNode(), hasParent.asNode(), bob.asNode());
        
        // Add to Nemo engine but don't trigger reasoning yet
        boolean success = infGraph.getNemoEngine().addFact("hasParent", 
            new String[]{"alice", "bob"});
        assertTrue(success, "Should successfully add fact");
        
        // Should now have pending facts
        pendingCount = infGraph.getNemoEngine().getPendingFactsCount();
        assertTrue(pendingCount > 0, "Should have pending facts");
        
        // Trigger reasoning
        success = infGraph.getNemoEngine().executeIncrementalReasoning();
        assertTrue(success, "Should successfully execute incremental reasoning");
        
        // Should have no pending facts after reasoning
        pendingCount = infGraph.getNemoEngine().getPendingFactsCount();
        assertEquals(0, pendingCount, "Should have no pending facts after reasoning");
    }
    
    /**
     * Get test rules for grandparent inference
     */
    private String getTestRules() {
        return "@export grandparent :- csv{}.\n\n" +
               "grandparent(?X, ?Z) :- hasParent(?X, ?Y), hasParent(?Y, ?Z).\n";
    }
}
