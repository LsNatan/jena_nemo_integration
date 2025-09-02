package org.apache.jena.reasoner.nemo;

import org.apache.jena.rdf.model.*;

/**
 * Vocabulary for Nemo reasoner configuration in RDF.
 */
public class NemoVocabulary {
    
    /** The namespace for Nemo reasoner vocabulary */
    public static final String NAMESPACE = "http://nemo.org/reasoner#";
    
    /** Create a property with the Nemo namespace */
    private static Property property(String localName) {
        return ResourceFactory.createProperty(NAMESPACE + localName);
    }
    
    /** Create a resource with the Nemo namespace */
    private static Resource resource(String localName) {
        return ResourceFactory.createResource(NAMESPACE + localName);
    }
    
    // Resource types
    
    /** Type for Nemo reasoner */
    public static final Resource NemoReasonerType = resource("NemoReasoner");
    
    /** Type for Nemo inference graph */
    public static final Resource NemoInfGraphType = resource("NemoInfGraph");
    
    /** Type for Nemo dataset */
    public static final Resource NemoDatasetType = resource("NemoDataset");
    
    // Properties for reasoner configuration
    
    /** Property for specifying the rules file path */
    public static final Property rulesFile = property("rulesFile");
    
    /** Property for specifying rules as text */
    public static final Property rulesText = property("rulesText");
    
    /** Property for specifying the base graph */
    public static final Property baseGraph = property("baseGraph");
    
    /** Property for specifying the schema graph */
    public static final Property schemaGraph = property("schemaGraph");
    
    /** Property for enabling derivation logging */
    public static final Property derivationLogging = property("derivationLogging");
    
    /** Property for specifying reasoning timeout */
    public static final Property reasoningTimeout = property("reasoningTimeout");
    
    /** Property for specifying maximum iterations */
    public static final Property maxIterations = property("maxIterations");
    
    // Properties for data conversion
    
    /** Property for specifying namespace mappings */
    public static final Property namespaceMapping = property("namespaceMapping");
    
    /** Property for enabling automatic RDFS rule generation */
    public static final Property generateRDFSRules = property("generateRDFSRules");
    
    /** Property for enabling automatic OWL rule generation */
    public static final Property generateOWLRules = property("generateOWLRules");
    
    // Additional properties for dataset configuration
    
    /** Property for enabling incremental reasoning */
    public static final Property incrementalReasoning = property("incrementalReasoning");
    
    /** Property for specifying the data file path */
    public static final Property dataFile = property("dataFile");
    
    /** Property for specifying the reasoner configuration */
    public static final Property reasoner = property("reasoner");
}
