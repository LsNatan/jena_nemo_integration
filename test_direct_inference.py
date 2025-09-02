#!/usr/bin/env python3

import subprocess
import sys

def run_test():
    """Test direct inference without Fuseki to isolate the issue"""
    
    # Create a simple Java test that directly tests the NemoInfGraph
    java_test = '''
import org.apache.jena.graph.Graph;
import org.apache.jena.graph.Node;
import org.apache.jena.graph.Triple;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.ModelFactory;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.reasoner.nemo.*;
import org.apache.jena.util.iterator.ExtendedIterator;
import java.io.FileInputStream;

public class DirectInferenceTest {
    public static void main(String[] args) {
        try {
            System.out.println("🧪 Testing direct NemoInfGraph without Fuseki...");
            
            // Load base data
            Model baseModel = ModelFactory.createDefaultModel();
            baseModel.read(new FileInputStream("examples/sample-data.ttl"), null, "TURTLE");
            System.out.println("📊 Loaded " + baseModel.size() + " base triples");
            
            // Create Nemo reasoner
            Model configModel = ModelFactory.createDefaultModel();
            Resource config = configModel.createResource();
            
            // Load rules
            String rulesText = java.nio.file.Files.readString(java.nio.file.Paths.get("examples/sample-rules.rls"));
            config.addProperty(NemoReasonerFactory.RULES_TEXT, rulesText);
            
            NemoReasoner reasoner = new NemoReasoner(NemoReasonerFactory.theInstance(), config);
            NemoInfGraph infGraph = new NemoInfGraph(baseModel.getGraph(), reasoner);
            
            System.out.println("🔧 Created NemoInfGraph, calling prepare()...");
            infGraph.prepare();
            
            System.out.println("🔍 Testing queries on inference graph...");
            
            // Test basic pattern matching
            Node hasParentPred = org.apache.jena.vocabulary.ResourceFactory.createProperty("http://example.org/hasParent").asNode();
            Triple pattern = Triple.create(Node.ANY, hasParentPred, Node.ANY);
            
            System.out.println("🔍 Querying for hasParent relationships...");
            ExtendedIterator<Triple> results = infGraph.find(pattern);
            
            int count = 0;
            while (results.hasNext()) {
                Triple triple = results.next();
                System.out.println("✅ Found: " + triple);
                count++;
            }
            results.close();
            
            System.out.println("📊 Total hasParent results: " + count);
            
            // Test if there are any triples at all
            System.out.println("🔍 Querying for ANY triples...");
            ExtendedIterator<Triple> allResults = infGraph.find(Node.ANY, Node.ANY, Node.ANY);
            
            int totalCount = 0;
            while (allResults.hasNext() && totalCount < 10) {
                Triple triple = allResults.next();
                System.out.println("✅ Found: " + triple);
                totalCount++;
            }
            allResults.close();
            
            System.out.println("📊 Total triples found: " + totalCount + " (showing first 10)");
            
        } catch (Exception e) {
            System.err.println("❌ Error: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
'''
    
    # Write the test file
    with open('/tmp/DirectInferenceTest.java', 'w') as f:
        f.write(java_test)
    
    print("🧪 Created direct inference test")
    return True

if __name__ == "__main__":
    run_test()
