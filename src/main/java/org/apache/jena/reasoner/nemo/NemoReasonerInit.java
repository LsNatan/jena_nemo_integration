package org.apache.jena.reasoner.nemo;

import org.apache.jena.assembler.Assembler;
import org.apache.jena.reasoner.ReasonerRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Initialization class for registering the Nemo reasoner with Jena.
 * This class should be called during application startup to make the Nemo reasoner
 * available through Jena's standard interfaces.
 */
public class NemoReasonerInit {
    
    private static final Logger logger = LoggerFactory.getLogger(NemoReasonerInit.class);
    private static boolean initialized = false;
    
    /**
     * Initialize the Nemo reasoner integration.
     * This method should be called once during application startup.
     */
    public static synchronized void init() {
        if (initialized) {
            logger.debug("Nemo reasoner already initialized");
            return;
        }
        
        try {
            logger.info("Initializing Nemo reasoner integration");
            
            // Register the Nemo reasoner factory
            ReasonerRegistry.theRegistry().register(NemoReasonerFactory.theInstance());
            logger.debug("Registered Nemo reasoner factory with URI: {}", 
                        NemoReasonerFactory.URI);
            
            // Register the assembler for creating Nemo reasoners from configuration
            Assembler.general.implementWith(NemoVocabulary.NemoReasonerType, 
                                          new NemoReasonerAssembler());
            logger.debug("Registered Nemo reasoner assembler");
            
            initialized = true;
            logger.info("Nemo reasoner integration initialized successfully");
            
        } catch (Exception e) {
            logger.error("Failed to initialize Nemo reasoner integration", e);
            throw new RuntimeException("Failed to initialize Nemo reasoner", e);
        }
    }
    
    /**
     * Check if the Nemo reasoner has been initialized.
     * @return true if initialized, false otherwise
     */
    public static boolean isInitialized() {
        return initialized;
    }
    
    /**
     * Get the Nemo reasoner factory instance.
     * Initializes the integration if not already done.
     * @return the NemoReasonerFactory instance
     */
    public static NemoReasonerFactory getReasonerFactory() {
        if (!initialized) {
            init();
        }
        return NemoReasonerFactory.theInstance();
    }
}
