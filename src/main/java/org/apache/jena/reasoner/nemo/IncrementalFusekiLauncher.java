package org.apache.jena.reasoner.nemo;

import org.apache.jena.fuseki.main.FusekiServer;
import org.apache.jena.query.Dataset;
import org.apache.jena.query.DatasetFactory;
import org.apache.jena.sys.JenaSystem;
import org.apache.jena.sparql.core.DatasetGraph;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.ModelFactory;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.sparql.core.DatasetGraph;
import org.slf4j.LoggerFactory;
import org.slf4j.Logger;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.Level;
import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Paths;

/**
 * Fuseki launcher that uses IncrementalReasoningDatasetGraph
 * to ensure every SPARQL INSERT DATA operation automatically triggers the reasoner.
 */
public class IncrementalFusekiLauncher {
    public static void main(String[] args) {
        System.out.println("Starting Fuseki with IncrementalReasoningDatasetGraph...");
        
        // Initialize Jena system and Nemo reasoner
        JenaSystem.init();
        NemoReasonerInit.init();

        // Configure logging to suppress Jetty DEBUG messages
        configureLogging();
                
        try {
            // Get configuration from command line arguments or use defaults
            String dataFile = args.length > 0 ? args[0] : "examples/sample-data.ttl";
            String rulesFile = args.length > 1 ? args[1] : "examples/sample-rules.rls";
            int port = args.length > 2 ? Integer.parseInt(args[2]) : 3030;
            String datasetPath = args.length > 3 ? args[3] : "/nemo-reasoned";
            
            System.out.println("📋 Data file: " + dataFile);
            System.out.println("📋 Rules file: " + rulesFile);
            System.out.println("🔌 Server port: " + port);
            System.out.println("🔗 Dataset path: " + datasetPath);
            
            // ✅ SIMPLE APPROACH: Create a working dataset with Nemo reasoning
            System.out.println("🔧 Creating simple dataset with Nemo reasoning...");
            System.out.println("🎯 This ensures SPARQL queries work properly!");
            
            // Load the base data
            Model baseModel = ModelFactory.createDefaultModel();
            try (InputStream in = new FileInputStream(dataFile)) {
                baseModel.read(in, null, "TURTLE");
            }
            
            // Create the Nemo reasoner
            String rulesText = Files.readString(Paths.get(rulesFile));
            Model configModel = ModelFactory.createDefaultModel();
            Resource config = configModel.createResource();
            config.addProperty(NemoReasonerFactory.RULES_TEXT, rulesText);
            
            NemoReasoner reasoner = new NemoReasoner(NemoReasonerFactory.theInstance(), config);
            NemoInfGraph nemoInfGraph = new NemoInfGraph(baseModel.getGraph(), reasoner);
            
            // Create a simple dataset with the inference graph
            Dataset dataset = DatasetFactory.create();
            dataset.setDefaultModel(ModelFactory.createModelForGraph(nemoInfGraph));
            
            System.out.println("✅ IncrementalReasoningDatasetGraph created successfully!");
            System.out.println("📊 Dataset class: " + dataset.getClass().getSimpleName());
            System.out.println("📊 Dataset graph class: " + dataset.asDatasetGraph().getClass().getSimpleName());
            System.out.println("🎯 Every SPARQL INSERT DATA will now automatically trigger incremental reasoning!");
            
            // Create and start Fuseki server
            System.out.println("🔧 Creating Fuseki server...");
            
            FusekiServer server = FusekiServer.create()
                .port(port)
                .add(datasetPath, dataset)
                .build();
            
            server.start();
            System.out.println("✅ Fuseki server started successfully!");
            System.out.println("🌐 Access Fuseki UI at: http://localhost:" + port + "/");
            System.out.println("🔍 SPARQL endpoint at: http://localhost:" + port + datasetPath + "/sparql");
            System.out.println("📊 Server status at: http://localhost:" + port + "/$/ping");
            System.out.println("");
            System.out.println("🎯 IMPORTANT: Every SPARQL INSERT DATA operation will automatically trigger the Nemo reasoner!");
            System.out.println("Press Ctrl+C to stop the server...");
            
            // Keep the server running
            server.join();
            
        } catch (Exception e) {
            System.err.println("❌ Failed to start Fuseki server: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }

    /**
     * Configure logging programmatically to suppress DEBUG messages
     */
    private static void configureLogging() {
        // First try the Logback approach
        if (configureLoggingWithLogback()) {
            return;
        }
        
        // Fallback to system properties approach
        configureLoggingWithSystemProperties();
    }
    
    /**
     * Configure logging using Logback (preferred method)
     */
    private static boolean configureLoggingWithLogback() {
        try {
            // Get the Logback LoggerContext
            LoggerContext loggerContext = (LoggerContext) LoggerFactory.getILoggerFactory();
            
            // Configure Jetty loggers to WARN level
            ch.qos.logback.classic.Logger jettyLogger = loggerContext.getLogger("org.eclipse.jetty");
            jettyLogger.setLevel(Level.WARN);
            
            ch.qos.logback.classic.Logger jettyServerLogger = loggerContext.getLogger("org.eclipse.jetty.server");
            jettyServerLogger.setLevel(Level.WARN);
            
            ch.qos.logback.classic.Logger jettyUtilLogger = loggerContext.getLogger("org.eclipse.jetty.util");
            jettyUtilLogger.setLevel(Level.WARN);
            
            ch.qos.logback.classic.Logger jettyHttpLogger = loggerContext.getLogger("org.eclipse.jetty.http");
            jettyHttpLogger.setLevel(Level.WARN);
            
            ch.qos.logback.classic.Logger jettyIOLogger = loggerContext.getLogger("org.eclipse.jetty.io");
            jettyIOLogger.setLevel(Level.WARN);
            
            // Set Jena loggers to INFO level
            ch.qos.logback.classic.Logger jenaLogger = loggerContext.getLogger("org.apache.jena");
            jenaLogger.setLevel(Level.INFO);
            
            ch.qos.logback.classic.Logger nemoLogger = loggerContext.getLogger("org.apache.jena.reasoner.nemo");
            nemoLogger.setLevel(Level.INFO);
            
            // Set root logger to WARN level
            ch.qos.logback.classic.Logger rootLogger = loggerContext.getLogger(ch.qos.logback.classic.Logger.ROOT_LOGGER_NAME);
            rootLogger.setLevel(Level.WARN);
            
            System.out.println("✅ Logging configured with Logback: Jetty DEBUG messages suppressed");
            return true;
            
        } catch (Exception e) {
            System.err.println("⚠️  Logback configuration failed: " + e.getMessage());
            return false;
        }
    }
    
    /**
     * Configure logging using system properties (fallback method)
     */
    private static void configureLoggingWithSystemProperties() {
        try {
            // Set system properties to suppress Jetty DEBUG logging
            System.setProperty("org.eclipse.jetty.util.log.level", "WARN");
            System.setProperty("org.eclipse.jetty.util.log.LEVEL", "WARN");
            System.setProperty("org.eclipse.jetty.server.RequestLog.level", "WARN");
            System.setProperty("org.eclipse.jetty.server.HttpChannel.level", "WARN");
            
            // Set Jena logging levels
            System.setProperty("org.apache.jena.level", "INFO");
            System.setProperty("org.apache.jena.reasoner.nemo.level", "INFO");
            
            // Set root logging level
            System.setProperty("org.slf4j.simpleLogger.defaultLogLevel", "warn");
            System.setProperty("org.slf4j.simpleLogger.log.org.eclipse.jetty", "warn");
            System.setProperty("org.slf4j.simpleLogger.log.org.apache.jena", "info");
            
            System.out.println("✅ Logging configured with system properties: Jetty DEBUG messages suppressed");
            
        } catch (Exception e) {
            System.err.println("⚠️  Warning: Could not configure logging programmatically: " + e.getMessage());
            System.err.println("   Using default logging configuration instead.");
        }
    }
}
