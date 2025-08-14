import org.apache.jena.reasoner.nemo.NemoEngineJNI;

public class TestNemoJNI {
    public static void main(String[] args) {
        System.out.println("Testing Nemo JNI integration...");
        
        try {
            // Test with a rule that has an output directive
            String rules = "@output test.\ntest(X) :- hasParent(X, Y).";
            System.out.println("Testing with rules: " + rules);
            
            NemoEngineJNI engine = new NemoEngineJNI(rules);
            System.out.println("✅ Engine created successfully");
            
            // Test adding a fact
            boolean factAdded = engine.addFact("hasParent", new String[]{"alice", "john"});
            System.out.println("Fact added: " + factAdded);
            
            // Test reasoning
            boolean reasoningSuccess = engine.executeReasoning();
            System.out.println("Reasoning executed: " + reasoningSuccess);
            
            // Test getting output predicates
            String[] outputPredicates = engine.getOutputPredicates();
            System.out.println("Output predicates: " + (outputPredicates != null ? java.util.Arrays.toString(outputPredicates) : "null"));
            
            // Test querying results
            if (outputPredicates != null && outputPredicates.length > 0) {
                var results = engine.queryPredicate(outputPredicates[0]);
                int count = 0;
                while (results.hasNext()) {
                    results.next();
                    count++;
                }
                System.out.println("Query results: " + count + " rows");
            }
            
            // Clean up
            engine.dispose();
            System.out.println("✅ Test completed successfully");
            
        } catch (Exception e) {
            System.err.println("❌ Test failed: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
