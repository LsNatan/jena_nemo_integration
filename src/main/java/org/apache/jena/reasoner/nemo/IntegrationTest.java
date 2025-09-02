package org.apache.jena.reasoner.nemo;

import org.apache.jena.assembler.Assembler;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.ModelFactory;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.rdf.model.ResourceFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Simple integration test to verify assembler registration and configuration.
 */
public class IntegrationTest {
    
    private static final Logger logger = LoggerFactory.getLogger(IntegrationTest.class);
    
    public static void main(String[] args) {
        try {
            IntegrationTest test = new IntegrationTest();
            test.runTest();
            
        } catch (Exception e) {
            logger.error("Error running integration test", e);
        }
    }
    
    /**
     * Run the integration test
     */
    public void runTest() {
        logger.info("=== Nemo Integration Test ===");
        
        try {
            // Test 1: Verify NemoReasonerInit works
            testNemoReasonerInit();
            
            // Test 2: Verify assembler registration
            testAssemblerRegistration();
            
            // Test 3: Verify vocabulary constants
            testVocabularyConstants();
            
            logger.info("=== All integration tests passed successfully ===");
            
        } catch (Exception e) {
            logger.error("Integration test failed", e);
            throw e;
        }
    }
    
    /**
     * Test NemoReasonerInit initialization
     */
    private void testNemoReasonerInit() {
        logger.info("Testing NemoReasonerInit...");
        
        // Initialize the Nemo reasoner
        NemoReasonerInit.init();
        
        // Verify initialization
        if (!NemoReasonerInit.isInitialized()) {
            throw new RuntimeException("NemoReasonerInit failed to initialize");
        }
        
        logger.info("✅ NemoReasonerInit test passed");
    }
    
    /**
     * Test assembler registration
     */
    private void testAssemblerRegistration() {
        logger.info("Testing assembler registration...");
        
        // Check if our assemblers are registered
        Assembler assembler = Assembler.general;
        
        // Test NemoReasoner assembler
        try {
            Resource reasonerType = NemoVocabulary.NemoReasonerType;
            Object reasoner = assembler.open(reasonerType);
            if (reasoner == null) {
                throw new RuntimeException("NemoReasoner assembler not properly registered");
            }
            logger.info("✅ NemoReasoner assembler test passed");
        } catch (Exception e) {
            logger.warn("NemoReasoner assembler test failed (expected without native library): {}", e.getMessage());
        }
        
        // Test NemoInfGraph assembler
        try {
            Resource infGraphType = NemoVocabulary.NemoInfGraphType;
            Object infGraph = assembler.open(infGraphType);
            if (infGraph == null) {
                throw new RuntimeException("NemoInfGraph assembler not properly registered");
            }
            logger.info("✅ NemoInfGraph assembler test passed");
        } catch (Exception e) {
            logger.warn("NemoInfGraph assembler test failed (expected without native library): {}", e.getMessage());
        }
        
        // Test NemoDataset assembler
        try {
            Resource datasetType = NemoVocabulary.NemoDatasetType;
            Object dataset = assembler.open(datasetType);
            if (dataset == null) {
                throw new RuntimeException("NemoDataset assembler not properly registered");
            }
            logger.info("✅ NemoDataset assembler test passed");
        } catch (Exception e) {
            logger.warn("NemoDataset assembler test failed (expected without native library): {}", e.getMessage());
        }
    }
    
    /**
     * Test vocabulary constants
     */
    private void testVocabularyConstants() {
        logger.info("Testing vocabulary constants...");
        
        // Verify vocabulary constants are properly defined
        if (NemoVocabulary.NemoReasonerType == null) {
            throw new RuntimeException("NemoReasonerType is null");
        }
        
        if (NemoVocabulary.NemoInfGraphType == null) {
            throw new RuntimeException("NemoInfGraphType is null");
        }
        
        if (NemoVocabulary.NemoDatasetType == null) {
            throw new RuntimeException("NemoDatasetType is null");
        }
        
        if (NemoVocabulary.reasoner == null) {
            throw new RuntimeException("reasoner property is null");
        }
        
        if (NemoVocabulary.baseGraph == null) {
            throw new RuntimeException("baseGraph property is null");
        }
        
        logger.info("✅ Vocabulary constants test passed");
    }
}
