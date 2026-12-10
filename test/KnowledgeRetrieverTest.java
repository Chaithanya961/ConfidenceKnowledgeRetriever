import exception.EmptyQueryException;
import exception.KnowledgeBaseEmptyException;
import main.Main;
import model.Document;
import model.Query;
import model.Result;
import service.InMemoryRetriever;
import service.ResponseDecider;

import java.util.Collections;
import java.util.List;

/**
 * Assertion-based unit and integration tests for ConfidenceKnowledgeRetriever.
 * Run with: java -ea -cp out KnowledgeRetrieverTest
 */
public class KnowledgeRetrieverTest {

    public static void main(String[] args) throws Exception {
        testEmptyKnowledgeBaseThrows();
        testEmptyAndInvalidQueriesThrow();
        testQueryTokenization();
        testJaccardSimilarityAndSorting();
        testFindByIdAndUpdate();
        testResponseDeciderBoundaries();
        testEndToEndThreeQueryTypes();
        System.out.println("All KnowledgeRetrieverTest assertions passed.");
    }

    private static void testEmptyKnowledgeBaseThrows() throws EmptyQueryException {
        InMemoryRetriever emptyRetriever = new InMemoryRetriever();
        boolean threw = false;
        try {
            emptyRetriever.retrieve(new Query("What is JVM?"));
        } catch (KnowledgeBaseEmptyException e) {
            threw = true;
        }
        assert threw : "Expected KnowledgeBaseEmptyException when no documents are loaded.";
    }

    private static void testEmptyAndInvalidQueriesThrow() throws KnowledgeBaseEmptyException {
        InMemoryRetriever retriever = new InMemoryRetriever();
        Main.loadSampleDocuments(retriever);

        for (String badInput : new String[]{null, "", "   ", "?!.,---"}) {
            boolean threw = false;
            try {
                retriever.retrieve(badInput == null ? null : new Query(badInput));
            } catch (EmptyQueryException e) {
                threw = true;
            }
            assert threw : "Expected EmptyQueryException for input: " + badInput;
        }
    }

    private static void testQueryTokenization() {
        Query query = new Query("  What is JVM, in Java?! ");
        List<String> tokens = query.tokenize();
        assert tokens.equals(List.of("what", "is", "jvm", "in", "java"))
                : "Unexpected tokens: " + tokens;
    }

    private static void testJaccardSimilarityAndSorting() throws EmptyQueryException, KnowledgeBaseEmptyException {
        InMemoryRetriever retriever = new InMemoryRetriever();
        retriever.addDocument(new Document("D1", "java streams", "filter map", "Answer 1"));
        retriever.addDocument(new Document("D2", "java streams api", "stream pipeline", "Answer 2"));
        retriever.addDocument(new Document("D3", "python django", "web framework", "Answer 3"));

        List<Result> results = retriever.retrieve(new Query("java streams"));
        assert results.size() == 2 : "Zero-score D3 should be filtered out, got: " + results.size();
        assert results.get(0).getDocument().getId().equals("D1") : "D1 should rank first.";
        assert Math.abs(results.get(0).getScore() - 1.0) < 1e-9 : "Expected score 1.0 for exact match.";
        assert results.get(0).getScore() > results.get(1).getScore() : "Results must be sorted descending.";
    }

    private static void testFindByIdAndUpdate() {
        InMemoryRetriever retriever = new InMemoryRetriever();
        retriever.addDocument(new Document("D1", "Old Title", "old content", "Old Answer"));
        retriever.addDocument(new Document("D1", "New Title", "new content", "New Answer"));

        assert retriever.size() == 1 : "Updating existing ID should not create duplicate.";
        assert retriever.findById("D1").isPresent() : "Expected D1 to exist.";
        assert retriever.findById("D1").get().getTitle().equals("New Title") : "Expected updated title.";
        assert retriever.findById("MISSING").isEmpty() : "Expected empty Optional for missing ID.";
    }

    private static void testResponseDeciderBoundaries() {
        ResponseDecider decider = new ResponseDecider();
        Document doc = new Document("D1", "Title", "content", "Direct Answer");

        assert decider.decide(Collections.emptyList()).equals("I don't know.");
        assert decider.decide((Result) null).equals("I don't know.");
        assert decider.decide(new Result(doc, 0.75)).equals("Direct Answer");
        assert decider.decide(new Result(doc, 0.90)).equals("Direct Answer");
        assert decider.decide(new Result(doc, 0.7499)).equals("Low confidence: Direct Answer");
        assert decider.decide(new Result(doc, 0.40)).equals("Low confidence: Direct Answer");
        assert decider.decide(new Result(doc, 0.3999)).equals("I don't know.");
        assert decider.decide(new Result(doc, 0.10)).equals("I don't know.");
    }

    private static void testEndToEndThreeQueryTypes() throws EmptyQueryException, KnowledgeBaseEmptyException {
        InMemoryRetriever retriever = new InMemoryRetriever();
        ResponseDecider decider = new ResponseDecider();
        int count = Main.loadSampleDocuments(retriever);
        assert count == 12 : "Expected 12 sample documents.";

        // 1. Exact match (>= 0.75)
        List<Result> exact = retriever.retrieve(new Query("What is JVM in Java?"));
        assert !exact.isEmpty() && exact.get(0).getScore() >= 0.75 : "Exact match should score >= 0.75.";
        assert !decider.decide(exact).startsWith("Low confidence:") && !decider.decide(exact).equals("I don't know.");

        // 2. Partial/vague match (0.40 - 0.75)
        List<Result> partial = retriever.retrieve(new Query("polymorphism in java"));
        assert !partial.isEmpty() : "Partial match should return results.";
        double partialScore = partial.get(0).getScore();
        assert partialScore >= 0.40 && partialScore < 0.75
                : "Expected partial score in [0.40, 0.75), got: " + partialScore;
        assert decider.decide(partial).startsWith("Low confidence: ");

        // 3. Unrelated question (< 0.40)
        List<Result> unrelated = retriever.retrieve(new Query("What is the cafeteria lunch menu today?"));
        double unrelatedScore = unrelated.isEmpty() ? 0.0 : unrelated.get(0).getScore();
        assert unrelatedScore < 0.40 : "Expected unrelated score < 0.40, got: " + unrelatedScore;
        assert decider.decide(unrelated).equals("I don't know.");
    }
}
