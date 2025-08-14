import org.apache.jena.fuseki.main.FusekiServer;
import org.apache.jena.rdf.model.*;
import org.apache.jena.riot.RDFDataMgr;
import org.apache.jena.sys.JenaSystem;
import org.apache.jena.query.Dataset;
import org.apache.jena.query.DatasetFactory;

public class ProgrammaticFusekiLauncher {
    public static void main(String[] args) {
        System.out.println("Starting Fuseki with programmatic data loading...");
        
        // Initialize Jena system
        JenaSystem.init();
        
        try {
            // Load the data directly
            Model model = RDFDataMgr.loadModel("examples/sample-data.ttl");
            System.out.println("✅ Data loaded: " + model.size() + " statements");
            
            // Create a dataset with the model
            Dataset dataset = DatasetFactory.create();
            dataset.setDefaultModel(model);
            
            // Create Fuseki server programmatically
            FusekiServer server = FusekiServer.create()
                .port(3030)
                .add("/test", dataset)
                .build();
            
            server.start();
            System.out.println("✅ Fuseki server started successfully!");
            System.out.println("🌐 Access Fuseki UI at: http://localhost:3030/");
            System.out.println("🔍 SPARQL endpoint at: http://localhost:3030/test/sparql");
            System.out.println("📊 Server status at: http://localhost:3030/$/ping");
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
