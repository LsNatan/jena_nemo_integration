import org.apache.jena.rdf.model.*;
import org.apache.jena.riot.RDFDataMgr;
import org.apache.jena.sys.JenaSystem;

public class DataTest {
    public static void main(String[] args) {
        System.out.println("Testing data loading...");
        
        // Initialize Jena system
        JenaSystem.init();
        
        try {
            // Load the data file directly
            Model model = RDFDataMgr.loadModel("examples/sample-data.ttl");
            
            System.out.println("✅ Data loaded successfully!");
            System.out.println("📊 Number of statements: " + model.size());
            
            // List some triples
            System.out.println("\n📋 Sample triples:");
            StmtIterator iter = model.listStatements();
            int count = 0;
            while (iter.hasNext() && count < 10) {
                Statement stmt = iter.next();
                System.out.println("  " + stmt.getSubject() + " " + stmt.getPredicate() + " " + stmt.getObject());
                count++;
            }
            
            // Test specific query
            System.out.println("\n🔍 Testing hasParent relationships:");
            StmtIterator hasParentIter = model.listStatements(null, model.createProperty("http://example.org/hasParent"), (RDFNode) null);
            while (hasParentIter.hasNext()) {
                Statement stmt = hasParentIter.next();
                System.out.println("  " + stmt.getSubject() + " hasParent " + stmt.getObject());
            }
            
        } catch (Exception e) {
            System.err.println("❌ Failed to load data: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
