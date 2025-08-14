package org.apache.jena.reasoner.nemo;

import org.apache.jena.assembler.Assembler;
import org.apache.jena.assembler.Mode;
import org.apache.jena.assembler.assemblers.AssemblerBase;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.reasoner.Reasoner;

/**
 * Assembler for creating Nemo reasoner instances from RDF configuration.
 * This enables configuration of Nemo reasoners through Jena's assembler framework.
 */
public class NemoReasonerAssembler extends AssemblerBase {
    
    @Override
    public Object open(Assembler a, Resource root, Mode mode) {
        checkType(root, NemoVocabulary.NemoReasonerType);
        return createNemoReasoner(a, root);
    }
    
    /**
     * Create a Nemo reasoner from the configuration resource
     */
    private Reasoner createNemoReasoner(Assembler a, Resource root) {
        NemoReasonerFactory factory = NemoReasonerFactory.theInstance();
        return factory.create(root);
    }
}
