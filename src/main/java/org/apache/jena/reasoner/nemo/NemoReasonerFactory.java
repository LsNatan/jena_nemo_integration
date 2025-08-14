package org.apache.jena.reasoner.nemo;

import org.apache.jena.rdf.model.*;
import org.apache.jena.reasoner.*;
import org.apache.jena.vocabulary.ReasonerVocabulary;

/**
 * Factory for creating Nemo reasoner instances.
 * This factory allows integration of the Nemo datalog reasoner into Jena's inference framework.
 */
public class NemoReasonerFactory implements ReasonerFactory {
    
    /** Single global instance of this factory */
    private static NemoReasonerFactory theInstance = new NemoReasonerFactory();
    
    /** Static URI for this reasoner type */
    public static final String URI = "http://nemo.org/reasoner/NemoReasoner";
    
    /** Cache of the capabilities description */
    protected Model capabilities;
    
    /** Property for specifying the rules file */
    public static final Property RULES_FILE = ResourceFactory.createProperty(URI + "#rulesFile");
    
    /** Property for specifying rules as text */
    public static final Property RULES_TEXT = ResourceFactory.createProperty(URI + "#rulesText");
    
    /**
     * Return the single global instance of this factory
     */
    public static NemoReasonerFactory theInstance() {
        return theInstance;
    }
    
    /**
     * Constructor method that builds an instance of the associated Reasoner
     * @param configuration a set of arbitrary configuration information to be 
     * passed the reasoner, encoded as RDF properties of a base configuration resource,
     * can be null in no custom configuration is required.
     */
    @Override
    public Reasoner create(Resource configuration) {
        return new NemoReasoner(this, configuration);
    }
   
    /**
     * Return a description of the capabilities of this reasoner encoded in
     * RDF. This method is normally called by the ReasonerRegistry which caches
     * the resulting information so dynamically creating here is not really an overhead.
     */
    @Override
    public Model getCapabilities() {
        if (capabilities == null) {
            capabilities = ModelFactory.createDefaultModel();
            Resource base = capabilities.createResource(getURI());
            base.addProperty(ReasonerVocabulary.nameP, "Nemo Datalog Reasoner")
                .addProperty(ReasonerVocabulary.descriptionP, "Datalog reasoner based on the Nemo engine")
                .addProperty(ReasonerVocabulary.versionP, "1.0")
                .addProperty(ReasonerVocabulary.supportsP, ReasonerVocabulary.individualAsThingP);
        }
        return capabilities;
    }
    
    /**
     * Return the URI labelling this type of reasoner
     */
    @Override
    public String getURI() {
        return URI;
    }
}
