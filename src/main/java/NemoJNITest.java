public class NemoJNITest {
    static {
        try {
            System.loadLibrary("nemo_jni");
            System.out.println("✅ Nemo JNI library loaded successfully");
        } catch (UnsatisfiedLinkError e) {
            System.err.println("❌ Failed to load Nemo JNI library: " + e.getMessage());
            System.exit(1);
        }
    }
    
    // Native method declarations - these must match the Rust JNI function names
    private native long loadProgram(String rules);
    private native boolean executeReasoning(long enginePtr);
    private native String[][] queryTriples(long enginePtr, String predicate);
    private native boolean addFact(long enginePtr, String predicate, String[] terms);
    private native void freeEngine(long enginePtr);
    private native String[] getOutputPredicates(long enginePtr);
    
    public static void main(String[] args) {
        System.out.println("Testing Nemo JNI integration...");
        
        NemoJNITest test = new NemoJNITest();
        
        try {
            // Test with a simple rule
            String rules = "test(X) :- hasParent(X, Y).";
            System.out.println("Testing with rules: " + rules);
            
            long enginePtr = test.loadProgram(rules);
            if (enginePtr == 0) {
                System.err.println("❌ Failed to load program");
                return;
            }
            System.out.println("✅ Program loaded successfully");
            
            // Test adding a fact
            boolean factAdded = test.addFact(enginePtr, "hasParent", new String[]{"alice", "john"});
            System.out.println("Fact added: " + factAdded);
            
            // Test reasoning
            boolean reasoningSuccess = test.executeReasoning(enginePtr);
            System.out.println("Reasoning executed: " + reasoningSuccess);
            
            // Test getting output predicates
            String[] outputPredicates = test.getOutputPredicates(enginePtr);
            System.out.println("Output predicates: " + (outputPredicates != null ? java.util.Arrays.toString(outputPredicates) : "null"));
            
            // Test querying results
            if (outputPredicates != null && outputPredicates.length > 0) {
                String[][] results = test.queryTriples(enginePtr, outputPredicates[0]);
                System.out.println("Query results: " + (results != null ? results.length : 0) + " rows");
            }
            
            // Clean up
            test.freeEngine(enginePtr);
            System.out.println("✅ Test completed successfully");
            
        } catch (Exception e) {
            System.err.println("❌ Test failed: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
