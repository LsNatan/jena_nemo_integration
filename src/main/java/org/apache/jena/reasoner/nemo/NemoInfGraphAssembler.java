package org.apache.jena.reasoner.nemo;

import org.apache.jena.assembler.Assembler;
import org.apache.jena.assembler.Mode;
import org.apache.jena.assembler.assemblers.AssemblerBase;
import org.apache.jena.graph.Graph;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.reasoner.InfGraph;
import org.apache.jena.reasoner.Reasoner;
import org.apache.jena.util.FileManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Assembler for creating Nemo inference graphs from RDF configuration.
 * This enables configuration of Nemo inference graphs through Jena's assembler framework.
 */
public class NemoInfGraphAssembler extends AssemblerBase {
    
    private static final Logger logger = LoggerFactory.getLogger(NemoInfGraphAssembler.class);
    
    @Override
    public Object open(Assembler a, Resource root, Mode mode) {
        checkType(root, NemoVocabulary.NemoInfGraphType);
        return createNemoInfGraph(a, root, mode);
    }
    
    /**
     * Create a Nemo inference graph from the configuration resource
     */
    private InfGraph createNemoInfGraph(Assembler a, Resource root, Mode mode) {
        // Get the base model
        Model baseModel = getBaseModel(a, root, mode);
        
        // Get the Nemo reasoner
        Reasoner reasoner = getNemoReasoner(a, root);
        
        // Create the inference graph
        InfGraph infGraph = reasoner.bind(baseModel.getGraph());
        
        logger.debug("Created Nemo inference graph with {} base triples", baseModel.size());
        
        return infGraph;
    }
    
    /**
     * Get the base model from the configuration
     */
    private Model getBaseModel(Assembler a, Resource root, Mode mode) {
        Resource baseModelResource = getUniqueResource(root, NemoVocabulary.baseGraph);
        if (baseModelResource != null) {
            return a.openModel(baseModelResource, mode);
        }
        
        // If no base model specified, create an empty one
        logger.warn("No base model specified in Nemo inference graph configuration");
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
        logger.warn("No reasoner specified in Nemo inference graph configuration, using default");
        NemoReasonerFactory factory = NemoReasonerFactory.theInstance();
        return factory.create(null);
    }
}
