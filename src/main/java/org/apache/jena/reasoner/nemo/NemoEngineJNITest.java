package org.apache.jena.reasoner.nemo;

public class NemoEngineJNITest {
    static {
        try {
            System.loadLibrary("nemo_jni");
            System.out.println("✅ Nemo JNI library loaded successfully");
        } catch (UnsatisfiedLinkError e) {
            System.err.println("❌ Failed to load Nemo JNI library: " + e.getMessage());
            System.exit(1);
        }
    }
    

    
    public static void main(String[] args) {
        System.out.println("Testing Nemo JNI integration...");
        
        NemoEngineJNI test = new NemoEngineJNI("test(X) :- hasParent(X, Y).");
        
        try {
            System.out.println("✅ Program loaded successfully");
            
            // Test adding a fact
            boolean factAdded = test.addFact("hasParent", new String[]{"test_subject", "test_object"});
            System.out.println("Fact added: " + factAdded);
            
            // Test reasoning
            boolean reasoningSuccess = test.executeReasoning();
            System.out.println("Reasoning executed: " + reasoningSuccess);
            
            // Test getting output predicates
            String[] outputPredicates = test.getOutputPredicates();
            System.out.println("Output predicates: " + (outputPredicates != null ? java.util.Arrays.toString(outputPredicates) : "null"));
            
            // Test querying results
            if (outputPredicates != null && outputPredicates.length > 0) {
                org.apache.jena.util.iterator.ExtendedIterator<org.apache.jena.graph.Triple> results = test.queryPredicate(outputPredicates[0]);
                int count = 0;
                while (results.hasNext()) {
                    results.next();
                    count++;
                }
                System.out.println("Query results: " + count + " rows");
            }
            
            // Clean up
            test.dispose();
            System.out.println("✅ Test completed successfully");
            
        } catch (Exception e) {
            System.err.println("❌ Test failed: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
