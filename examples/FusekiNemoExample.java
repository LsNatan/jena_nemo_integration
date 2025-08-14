package examples;

import org.apache.jena.assembler.Assembler;
import org.apache.jena.fuseki.main.FusekiServer;
import org.apache.jena.graph.Graph;
import org.apache.jena.query.*;
import org.apache.jena.rdf.model.*;
import org.apache.jena.reasoner.InfGraph;
import org.apache.jena.reasoner.Reasoner;
import org.apache.jena.reasoner.nemo.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Example demonstrating how to use Nemo reasoner with Fuseki.
 * This shows both programmatic usage and configuration-based setup.
 */
public class FusekiNemoExample {
    
    private static final Logger logger = LoggerFactory.getLogger(FusekiNemoExample.class);
    
    public static void main(String[] args) {
        try {
            // Initialize Nemo reasoner
            NemoReasonerInit.init();
            logger.info("Nemo reasoner initialized");
            
            // Example 1: Programmatic setup
            programmaticExample();
            
            // Example 2: Configuration-based setup  
            configurationExample();
            
            // Example 3: Fuseki server with Nemo reasoning
            // fusekiServerExample();
            
        } catch (Exception e) {
            logger.error("Example failed", e);
        }
    }
    
    /**
     * Example using programmatic API
     */
    static void programmaticExample() {
        logger.info("=== Programmatic Example ===");
        
        try {
            // Create base data
            Model baseModel = ModelFactory.createDefaultModel();
            addSampleData(baseModel);
            
            // Create reasoner with rules
            Model configModel = ModelFactory.createDefaultModel();
            Resource config = configModel.createResource();
            config.addProperty(NemoReasonerFactory.RULES_TEXT,
                "% Simple RDFS-like rules\n" +
                "@import type :- csv { resource=\"type.csv\" } .\n" +
                "@import subClassOf :- csv { resource=\"subclass.csv\" } .\n" +
                "\n" +
                "@export type .\n" +
                "type(?x, ?y) :- type(?x, ?z), subClassOf(?z, ?y) .\n" +
                "\n" +
                "@export subClassOf .\n" +
                "subClassOf(?x, ?z) :- subClassOf(?x, ?y), subClassOf(?y, ?z) .");
            
            NemoReasonerFactory factory = NemoReasonerFactory.theInstance();
            Reasoner reasoner = factory.create(config);
            
            // Create inference model
            InfGraph infGraph = reasoner.bind(baseModel.getGraph());
            Model infModel = ModelFactory.createModelForGraph(infGraph);
            
            // Query the model
            String queryString = """
                PREFIX ex: <http://example.org/>
                PREFIX rdf: <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
                
                SELECT ?person ?type WHERE {
                    ?person rdf:type ?type .
                }
                """;
            
            Query query = QueryFactory.create(queryString);
            try (QueryExecution qexec = QueryExecutionFactory.create(query, infModel)) {
                ResultSet results = qexec.execSelect();
                
                logger.info("Query results:");
                while (results.hasNext()) {
                    QuerySolution soln = results.nextSolution();
                    logger.info("  {} rdf:type {}", 
                              soln.get("person"), soln.get("type"));
                }
            }
            
        } catch (Exception e) {
            logger.error("Programmatic example failed", e);
        }
    }
    
    /**
     * Example using configuration file
     */
    static void configurationExample() {
        logger.info("=== Configuration Example ===");
        
        try {
            // Load configuration from file
            Model configModel = ModelFactory.createDefaultModel();
            configModel.read("file:examples/fuseki-config.ttl", "TURTLE");
            
            // Create dataset from configuration
            Resource datasetRes = configModel.getResource("#dataset");
            Dataset dataset = (Dataset) Assembler.general.open(datasetRes);
            
            // Query the dataset
            String queryString = """
                PREFIX ex: <http://example.org/>
                PREFIX rdfs: <http://www.w3.org/2000/01/rdf-schema#>
                
                SELECT ?x ?y WHERE {
                    ?x rdfs:subClassOf ?y .
                }
                """;
            
            Query query = QueryFactory.create(queryString);
            try (QueryExecution qexec = QueryExecutionFactory.create(query, dataset)) {
                ResultSet results = qexec.execSelect();
                
                logger.info("Subclass relationships:");
                while (results.hasNext()) {
                    QuerySolution soln = results.nextSolution();
                    logger.info("  {} rdfs:subClassOf {}", 
                              soln.get("x"), soln.get("y"));
                }
            }
            
        } catch (Exception e) {
            logger.error("Configuration example failed", e);
        }
    }
    
    /**
     * Example running Fuseki server with Nemo reasoning
     */
    static void fusekiServerExample() {
        logger.info("=== Fuseki Server Example ===");
        
        try {
            // Create Fuseki server with Nemo configuration
            FusekiServer server = FusekiServer.create()
                .port(3030)
                .parseConfigFile("examples/fuseki-config.ttl")
                .build();
            
            server.start();
            logger.info("Fuseki server started on http://localhost:3030/");
            logger.info("Available endpoints:");
            logger.info("  - http://localhost:3030/nemo-reasoned/sparql");
            logger.info("  - http://localhost:3030/nemo-reasoned/update");
            logger.info("  - http://localhost:3030/nemo-reasoned/data");
            
            // Keep server running
            server.join();
            
        } catch (Exception e) {
            logger.error("Fuseki server example failed", e);
        }
    }
    
    /**
     * Add sample data to the model
     */
    static void addSampleData(Model model) {
        String ns = "http://example.org/";
        
        Resource alice = model.createResource(ns + "alice");
        Resource bob = model.createResource(ns + "bob");
        Resource charlie = model.createResource(ns + "charlie");
        
        // Create classes dynamically based on data
        Resource baseClass = model.createResource(ns + "BaseClass");
        Resource subClass1 = model.createResource(ns + "SubClass1");
        Resource subClass2 = model.createResource(ns + "SubClass2");
        Resource subSubClass = model.createResource(ns + "SubSubClass");
        
        Property hasParent = model.createProperty(ns + "hasParent");
        Property teaches = model.createProperty(ns + "teaches");
        
        // Add type assertions
        model.add(alice, model.getProperty("http://www.w3.org/1999/02/22-rdf-syntax-ns#type"), subClass1);
        model.add(bob, model.getProperty("http://www.w3.org/1999/02/22-rdf-syntax-ns#type"), subClass1);  
        model.add(charlie, model.getProperty("http://www.w3.org/1999/02/22-rdf-syntax-ns#type"), subSubClass);
        
        // Add class hierarchy
        model.add(subClass1, model.getProperty("http://www.w3.org/2000/01/rdf-schema#subClassOf"), baseClass);
        model.add(subClass2, model.getProperty("http://www.w3.org/2000/01/rdf-schema#subClassOf"), baseClass);
        model.add(subSubClass, model.getProperty("http://www.w3.org/2000/01/rdf-schema#subClassOf"), subClass2);
        
        // Add relationships
        model.add(alice, hasParent, bob);
        model.add(charlie, teaches, alice);
        model.add(charlie, teaches, bob);
        
        logger.info("Added {} triples to base model", model.size());
    }
}
