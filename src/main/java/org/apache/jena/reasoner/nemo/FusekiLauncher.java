package org.apache.jena.reasoner.nemo;

import java.nio.file.Files;
import java.nio.file.Paths;

import org.apache.jena.fuseki.main.FusekiServer;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.ModelFactory;
import org.apache.jena.riot.RDFDataMgr;
import org.apache.jena.query.Dataset;
import org.apache.jena.query.DatasetFactory;
import org.apache.jena.reasoner.InfGraph;
import org.apache.jena.sparql.core.assembler.AssemblerUtils;
import org.apache.jena.sys.JenaSystem;

public class FusekiLauncher {
    public static void main(String[] args) {
        System.out.println("Starting Fuseki with Nemo reasoner integration...");
        
        // Initialize Jena system and Nemo reasoner
        JenaSystem.init();
        NemoReasonerInit.init();
        
        try {
            // Get configuration from command line arguments or use defaults
            String dataFile = args.length > 0 ? args[0] : "examples/sample-data.ttl";
            String rulesFile = args.length > 1 ? args[1] : "examples/sample-rules.rls";
            int port = args.length > 2 ? Integer.parseInt(args[2]) : 3030;
            String datasetPath = args.length > 3 ? args[3] : "/nemo-reasoned";
            
            // Load the data directly
            Model model = RDFDataMgr.loadModel(dataFile);
            System.out.println("✅ Data loaded: " + model.size() + " statements");
            
            // Create a dataset with Nemo reasoning
            Dataset dataset = DatasetFactory.create();
            dataset.setDefaultModel(model);
            
            // Apply Nemo reasoning to the dataset
            NemoReasoner reasoner = new NemoReasoner(NemoReasonerFactory.theInstance(), null, 
                Files.readString(Paths.get(rulesFile)));
            InfGraph infGraph = reasoner.bind(model.getGraph());
            infGraph.prepare(); // Execute reasoning
            
            // Create a new model with inferred triples
            Model reasonedModel = ModelFactory.createModelForGraph(infGraph);
            System.out.println("✅ Reasoning completed: " + reasonedModel.size() + " total statements");
            
            // Create dataset with reasoned model
            Dataset reasonedDataset = DatasetFactory.create();
            reasonedDataset.setDefaultModel(reasonedModel);
            
            // Create and start Fuseki server
            FusekiServer server = FusekiServer.create()
                .port(port)
                .add(datasetPath, reasonedDataset)
                .build();
            
            server.start();
            System.out.println("✅ Fuseki server started successfully!");
            System.out.println("🌐 Access Fuseki UI at: http://localhost:" + port + "/");
            System.out.println("🔍 SPARQL endpoint at: http://localhost:" + port + datasetPath + "/sparql");
            System.out.println("📊 Server status at: http://localhost:" + port + "/$/ping");
            System.out.println("");
            System.out.println("Press Ctrl+C to stop the server...");
            
            // Keep the server running
            server.join();
            
        } catch (Exception e) {
            System.err.println("❌ Failed to start Fuseki server: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }
}
