import org.apache.jena.reasoner.nemo.*;
import java.nio.file.Files;
import java.nio.file.Paths;

public class DebugNemoReasoning {
    public static void main(String[] args) {
        try {
            System.out.println("🧪 Testing Nemo reasoning directly...");
            
            // Load rules
            String rules = Files.readString(Paths.get("examples/sample-rules.rls"));
            System.out.println("📋 Loaded rules from file");
            
            // Create engine
            NemoEngineJNI engine = new NemoEngineJNI(rules);
            System.out.println("✅ Created Nemo engine");
            
            // Add some simple facts
            System.out.println("\n🔧 Adding facts...");
            boolean success1 = engine.addFact("hasParent", new String[]{"alice", "john"});
            boolean success2 = engine.addFact("hasParent", new String[]{"john", "grandpa"});
            boolean success3 = engine.addFact("hasParent", new String[]{"bob", "john"});
            
            System.out.println("✅ Added hasParent(alice, john): " + success1);
            System.out.println("✅ Added hasParent(john, grandpa): " + success2);
            System.out.println("✅ Added hasParent(bob, john): " + success3);
            
            // Execute reasoning
            System.out.println("\n🔄 Executing reasoning...");
            boolean reasoningSuccess = engine.executeReasoning();
            System.out.println("✅ Reasoning success: " + reasoningSuccess);
            
            // Check output predicates
            System.out.println("\n🔍 Checking output predicates...");
            String[] outputPredicates = engine.getOutputPredicates();
            if (outputPredicates != null) {
                System.out.println("📊 Found " + outputPredicates.length + " output predicates:");
                for (String pred : outputPredicates) {
                    System.out.println("  - " + pred);
                }
                
                // Query each predicate
                for (String pred : outputPredicates) {
                    System.out.println("\n🔍 Querying predicate: " + pred);
                    try {
                        org.apache.jena.util.iterator.ExtendedIterator<org.apache.jena.graph.Triple> results = engine.queryPredicate(pred);
                        int count = 0;
                        while (results.hasNext()) {
                            org.apache.jena.graph.Triple triple = results.next();
                            System.out.println("  ✅ " + triple);
                            count++;
                        }
                        results.close();
                        System.out.println("📊 Total results for " + pred + ": " + count);
                    } catch (Exception e) {
                        System.out.println("❌ Error querying " + pred + ": " + e.getMessage());
                    }
                }
            } else {
                System.out.println("❌ No output predicates found!");
            }
            
            // Clean up
            engine.dispose();
            
        } catch (Exception e) {
            System.err.println("❌ Error: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
