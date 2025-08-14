import org.apache.jena.fuseki.main.FusekiServer;
import org.apache.jena.sys.JenaSystem;

public class SimpleFusekiLauncher {
    public static void main(String[] args) {
        System.out.println("Starting Fuseki with Nemo reasoning engine...");
        
        // Initialize Jena system
        JenaSystem.init();
        
        try {
            // Create and start Fuseki server with Nemo reasoning configuration
            FusekiServer server = FusekiServer.create()
                .port(3030)
                .parseConfigFile("examples/fuseki-config.ttl")
                .build();
            
            server.start();
            System.out.println("✅ Fuseki server started successfully!");
            System.out.println("🌐 Access Fuseki UI at: http://localhost:3030/");
            System.out.println("🔍 SPARQL endpoint (nemo-reasoned) at: http://localhost:3030/nemo-reasoned/sparql");
            System.out.println("🔍 SPARQL endpoint (nemo-inline) at: http://localhost:3030/nemo-inline/sparql");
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
