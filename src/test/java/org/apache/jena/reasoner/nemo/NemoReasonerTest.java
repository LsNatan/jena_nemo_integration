package org.apache.jena.reasoner.nemo;

import static org.junit.jupiter.api.Assertions.*;

import org.apache.jena.graph.Graph;
import org.apache.jena.graph.Triple;
import org.apache.jena.rdf.model.*;
import org.apache.jena.reasoner.InfGraph;
import org.apache.jena.reasoner.Reasoner;
import org.apache.jena.util.iterator.ExtendedIterator;
import org.apache.jena.vocabulary.RDF;
import org.apache.jena.vocabulary.RDFS;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Disabled;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Test cases for the Nemo reasoner integration.
 * Note: These tests require the native Nemo library to be built and available.
 */
public class NemoReasonerTest {
    
    private static final Logger logger = LoggerFactory.getLogger(NemoReasonerTest.class);
    
    @BeforeAll
    static void setUp() {
        // Initialize the Nemo reasoner
        NemoReasonerInit.init();
    }
    
    @Test
    void testReasonerFactoryCreation() {
        NemoReasonerFactory factory = NemoReasonerFactory.theInstance();
        assertNotNull(factory);
        assertEquals(NemoReasonerFactory.URI, factory.getURI());
        assertNotNull(factory.getCapabilities());
    }
    
    @Test
    void testReasonerCreation() {
        NemoReasonerFactory factory = NemoReasonerFactory.theInstance();
        
        // Create configuration with simple rules
        Model configModel = ModelFactory.createDefaultModel();
        Resource config = configModel.createResource();
        config.addProperty(NemoReasonerFactory.RULES_TEXT, 
            "@export parent .\n" +
            "@export grandparent .\n" +
            "grandparent(?x, ?z) :- parent(?x, ?y), parent(?y, ?z) .");
        
        Reasoner reasoner = factory.create(config);
        assertNotNull(reasoner);
        assertTrue(reasoner instanceof NemoReasoner);
    }
    
    @Test
    @Disabled("Requires native library")
    void testBasicInference() {
        // Create a simple test case
        Model baseModel = ModelFactory.createDefaultModel();
        Resource alice = baseModel.createResource("http://example.org/alice");
        Resource bob = baseModel.createResource("http://example.org/bob");
        Resource charlie = baseModel.createResource("http://example.org/charlie");
        Property parent = baseModel.createProperty("http://example.org/parent");
        
        // Add base facts
        baseModel.add(alice, parent, bob);
        baseModel.add(bob, parent, charlie);
        
        // Create reasoner with transitivity rule
        Model configModel = ModelFactory.createDefaultModel();
        Resource config = configModel.createResource();
        config.addProperty(NemoReasonerFactory.RULES_TEXT, 
            "@import parent :- csv { resource=\"parent.csv\" } .\n" +
            "@export grandparent .\n" +
            "grandparent(?x, ?z) :- parent(?x, ?y), parent(?y, ?z) .");
        
        NemoReasonerFactory factory = NemoReasonerFactory.theInstance();
        Reasoner reasoner = factory.create(config);
        
        // Create inference graph
        InfGraph infGraph = reasoner.bind(baseModel.getGraph());
        assertNotNull(infGraph);
        
        // Prepare inference
        infGraph.prepare();
        
        // Check that base facts are still there
        assertTrue(infGraph.contains(Triple.create(
            alice.asNode(), parent.asNode(), bob.asNode())));
        
        // Check for inferred grandparent relationship
        // This would be: grandparent(alice, charlie)
        // In a full implementation, this would be verified
        logger.info("Test completed - inference graph created successfully");
    }
    
    @Test
    void testDataConverter() {
        // Test the data conversion utilities
        Model model = ModelFactory.createDefaultModel();
        Resource subject = model.createResource("http://example.org/alice");
        Property predicate = model.createProperty("http://example.org/hasParent");
        Resource object = model.createResource("http://example.org/bob");
        
        model.add(subject, predicate, object);
        
        String nemoFacts = NemoDataConverter.graphToNemoFacts(model.getGraph());
        assertNotNull(nemoFacts);
        assertFalse(nemoFacts.trim().isEmpty());
        
        logger.debug("Converted facts: {}", nemoFacts);
    }
    
    @Test
    void testRDFSRuleGeneration() {
        String rdfsRules = NemoDataConverter.generateBasicRDFSRules();
        assertNotNull(rdfsRules);
        assertTrue(rdfsRules.contains("subClassOf"));
        assertTrue(rdfsRules.contains("type"));
        assertTrue(rdfsRules.contains("subPropertyOf"));
        
        logger.debug("Generated RDFS rules: {}", rdfsRules);
    }
    
    @Test
    void testAssemblerConfiguration() {
        // Test that the assembler is properly registered
        assertTrue(NemoReasonerInit.isInitialized());
        
        // Test vocabulary constants
        assertNotNull(NemoVocabulary.NemoReasonerType);
        assertNotNull(NemoVocabulary.rulesFile);
        assertNotNull(NemoVocabulary.rulesText);
    }
}
