package org.apache.jena.reasoner.nemo;

import org.apache.jena.graph.Node;
import org.apache.jena.graph.NodeFactory;
import org.apache.jena.graph.Triple;
import org.apache.jena.rdf.model.*;
import org.apache.jena.reasoner.Reasoner;
import org.apache.jena.reasoner.ReasonerException;
import org.apache.jena.reasoner.ValidityReport;
import org.apache.jena.reasoner.InfGraph;
import org.apache.jena.util.FileManager;
import org.apache.jena.vocabulary.RDF;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;

/**
 * Test to verify that grandparent relationships are correctly inferred
 */
public class GrandparentTest {
    
    private static final Logger logger = LoggerFactory.getLogger(GrandparentTest.class);
    
    @Test
    void testGrandparentInference() {
        // Load the sample data
        Model baseModel = ModelFactory.createDefaultModel();
        InputStream in = FileManager.get().open("examples/sample-data.ttl");
        if (in == null) {
            throw new RuntimeException("Cannot find examples/sample-data.ttl");
        }
        baseModel.read(in, null, "TURTLE");
        
        logger.info("Loaded {} triples from sample data", baseModel.size());
        
        // Create reasoner with the sample rules
        NemoReasonerFactory factory = NemoReasonerFactory.theInstance();
        Model configModel = ModelFactory.createDefaultModel();
        Resource config = configModel.createResource();
        
        // Load the rules from the file
        InputStream rulesIn = FileManager.get().open("examples/sample-rules.rls");
        if (rulesIn == null) {
            throw new RuntimeException("Cannot find examples/sample-rules.rls");
        }
        
        String rulesText = "";
        try {
            rulesText = new String(rulesIn.readAllBytes());
        } catch (Exception e) {
            throw new RuntimeException("Failed to read rules file", e);
        }
        
        config.addProperty(NemoReasonerFactory.RULES_TEXT, rulesText);
        
        Reasoner reasoner = factory.create(config);
        
        // Create inference graph
        InfGraph infGraph = reasoner.bind(baseModel.getGraph());
        infGraph.prepare();
        
        // Check for inferred grandparent relationships
        // Based on the sample data:
        // - john hasParent grandpa
        // - bob hasParent john
        // - alice hasParent john
        // So: bob and alice should have grandpa as grandparent
        
        Node bobNode = NodeFactory.createURI("http://nemo.org/entity/<bob>");
        Node aliceNode = NodeFactory.createURI("http://nemo.org/entity/<alice>");
        Node grandpaNode = NodeFactory.createURI("http://nemo.org/entity/<grandpa>");
        Node grandparentNode = NodeFactory.createURI("http://example.org/grandparent");
        
        // Check that bob has grandpa as grandparent
        boolean bobHasGrandpa = infGraph.contains(Triple.create(bobNode, grandparentNode, grandpaNode));
        logger.info("Bob has grandpa as grandparent: {}", bobHasGrandpa);
        
        // Check that alice has grandpa as grandparent
        boolean aliceHasGrandpa = infGraph.contains(Triple.create(aliceNode, grandparentNode, grandpaNode));
        logger.info("Alice has grandpa as grandparent: {}", aliceHasGrandpa);
        
        // Also check for ancestor relationships
        Node ancestorNode = NodeFactory.createURI("http://example.org/ancestor");
        boolean bobHasGrandpaAncestor = infGraph.contains(Triple.create(bobNode, ancestorNode, grandpaNode));
        logger.info("Bob has grandpa as ancestor: {}", bobHasGrandpaAncestor);
        
        // Log all inferred triples for debugging
        logger.info("All inferred triples:");
        infGraph.find().forEachRemaining(triple -> {
            logger.info("  {}", triple);
        });
        
        // Assert that the relationships are inferred
        assert bobHasGrandpa : "Bob should have grandpa as grandparent";
        assert aliceHasGrandpa : "Alice should have grandpa as grandparent";
        assert bobHasGrandpaAncestor : "Bob should have grandpa as ancestor";
        
        logger.info("Grandparent inference test passed");
    }
}
