import org.apache.jena.reasoner.nemo.*;
import java.nio.file.Files;
import java.nio.file.Paths;

public class SimpleNemoTest {
    public static void main(String[] args) {
        try {
            System.out.println("🧪 Testing with simple rules...");
            
            // Load simplified rules
            String rules = Files.readString(Paths.get("simple-test.rls"));
            System.out.println("📋 Rules loaded:\n" + rules);
            
            // Create engine
            NemoEngineJNI engine = new NemoEngineJNI(rules);
            System.out.println("✅ Created Nemo engine");
            
            // Add simple facts
            System.out.println("\n🔧 Adding facts...");
            engine.addFact("hasParent", new String[]{"alice", "john"});
            engine.addFact("hasParent", new String[]{"john", "grandpa"});
            
            // Execute reasoning
            System.out.println("\n🔄 Executing reasoning...");
            boolean success = engine.executeReasoning();
            System.out.println("✅ Reasoning success: " + success);
            
            // Query specific predicates
            System.out.println("\n🔍 Querying ancestor...");
            var ancestorResults = engine.queryPredicate("ancestor");
            int ancestorCount = 0;
            while (ancestorResults.hasNext()) {
                System.out.println("  ✅ " + ancestorResults.next());
                ancestorCount++;
            }
            ancestorResults.close();
            System.out.println("📊 Ancestor results: " + ancestorCount);
            
            System.out.println("\n🔍 Querying grandparent...");
            var grandparentResults = engine.queryPredicate("grandparent");
            int grandparentCount = 0;
            while (grandparentResults.hasNext()) {
                System.out.println("  ✅ " + grandparentResults.next());
                grandparentCount++;
            }
            grandparentResults.close();
            System.out.println("📊 Grandparent results: " + grandparentCount);
            
            engine.dispose();
            
        } catch (Exception e) {
            System.err.println("❌ Error: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
