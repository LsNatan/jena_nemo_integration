package org.apache.jena.reasoner.nemo;

import org.apache.jena.assembler.Assembler;
import org.apache.jena.assembler.Mode;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.reasoner.InfGraph;
import org.apache.jena.reasoner.Reasoner;
import org.apache.jena.sparql.core.DatasetGraph;
import org.apache.jena.sparql.core.assembler.NamedDatasetAssembler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;

/**
 * Assembler for creating Nemo datasets from RDF configuration.
 * This enables configuration of Nemo datasets through Jena's assembler framework.
 * The created dataset will use NemoDatasetGraph to ensure all SPARQL operations
 * go through the Nemo inference graph for incremental reasoning.
 * 
 * Optionally supports IncrementalReasoningDatasetGraph for file-based loading
 * with automatic reasoning triggers on every INSERT DATA operation.
 */
public class NemoDatasetAssembler extends NamedDatasetAssembler {
    
    private static final Logger logger = LoggerFactory.getLogger(NemoDatasetAssembler.class);
    
    @Override
    public DatasetGraph createDataset(Assembler a, Resource root) {
        logger.debug("Creating Nemo dataset from configuration: {}", root);
        
        // Check if we should use IncrementalReasoningDatasetGraph
        if (shouldUseIncrementalReasoningDatasetGraph(root)) {
            return createIncrementalReasoningDatasetGraph(a, root);
        }
        
        // Use the standard NemoDatasetGraph approach
        return createStandardNemoDatasetGraph(a, root);
    }
    
    /**
     * Check if we should use IncrementalReasoningDatasetGraph based on configuration
     */
    private boolean shouldUseIncrementalReasoningDatasetGraph(Resource root) {
        // Check for specific property indicating incremental reasoning dataset
        if (root.hasProperty(NemoVocabulary.incrementalReasoning)) {
            return root.getProperty(NemoVocabulary.incrementalReasoning).getBoolean();
        }
        
        // Check if both data file and rules file are specified
        Resource dataFile = getUniqueResource(root, NemoVocabulary.dataFile);
        Resource rulesFile = getUniqueResource(root, NemoVocabulary.rulesFile);
        
        return dataFile != null && rulesFile != null;
    }
    
    /**
     * Create IncrementalReasoningDatasetGraph for file-based loading with automatic reasoning
     */
    private DatasetGraph createIncrementalReasoningDatasetGraph(Assembler a, Resource root) {
        logger.info("Creating IncrementalReasoningDatasetGraph for automatic reasoning on INSERT DATA");
        
        Resource dataFileResource = getUniqueResource(root, NemoVocabulary.dataFile);
        Resource rulesFileResource = getUniqueResource(root, NemoVocabulary.rulesFile);
        
        if (dataFileResource == null || rulesFileResource == null) {
            throw new RuntimeException("Both dataFile and rulesFile must be specified for IncrementalReasoningDatasetGraph");
        }
        
        String dataFile = dataFileResource.getURI();
        String rulesFile = rulesFileResource.getURI();
        
        logger.info("Using data file: {} and rules file: {}", dataFile, rulesFile);
        
        return new IncrementalReasoningDatasetGraph(dataFile, rulesFile);
    }
    
    /**
     * Create standard NemoDatasetGraph
     */
    private DatasetGraph createStandardNemoDatasetGraph(Assembler a, Resource root) {
        // Get the base model
        Model baseModel = getBaseModel(a, root);
        
        // Get the Nemo reasoner
        Reasoner reasoner = getNemoReasoner(a, root);
        
        // Create the inference graph
        InfGraph infGraph = reasoner.bind(baseModel.getGraph());
        
        if (!(infGraph instanceof NemoInfGraph)) {
            throw new RuntimeException("Expected NemoInfGraph, got: " + infGraph.getClass());
        }
        
        // Create our custom dataset graph that ensures all operations go through NemoInfGraph
        NemoDatasetGraph nemoDatasetGraph = new NemoDatasetGraph((NemoInfGraph) infGraph);
        
        logger.debug("Created Nemo dataset with {} base triples", baseModel.size());
        
        return nemoDatasetGraph;
    }
    
    /**
     * Shared DatasetGraph objects.
     * Subclasses may override for a different policy, or return null for "don't pool".
     */
    @Override
    public Map<String, DatasetGraph> pool() { 
        return sharedDatasetPool; 
    }
    
    /**
     * Get the base model from the configuration
     */
    private Model getBaseModel(Assembler a, Resource root) {
        Resource baseModelResource = getUniqueResource(root, NemoVocabulary.baseGraph);
        if (baseModelResource != null) {
            return a.openModel(baseModelResource);
        }
        
        // If no base model specified, create an empty one
        logger.warn("No base model specified in Nemo dataset configuration");
        return org.apache.jena.rdf.model.ModelFactory.createDefaultModel();
    }
    
    /**
     * Get the Nemo reasoner from the configuration
     */
    private Reasoner getNemoReasoner(Assembler a, Resource root) {
        Resource reasonerResource = getUniqueResource(root, NemoVocabulary.reasoner);
        if (reasonerResource != null) {
            Object reasoner = a.open(reasonerResource);
            if (reasoner instanceof Reasoner) {
                return (Reasoner) reasoner;
            } else {
                throw new RuntimeException("Expected Reasoner, got: " + reasoner.getClass());
            }
        }
        
        // If no reasoner specified, create a default one
        logger.warn("No reasoner specified in Nemo dataset configuration, using default");
        NemoReasonerFactory factory = NemoReasonerFactory.theInstance();
        return factory.create(null);
    }
}
