package main;

import exception.EmptyQueryException;
import exception.KnowledgeBaseEmptyException;
import model.Document;
import model.Query;
import model.Result;
import service.DocumentLoader;
import service.GeminiService;
import service.InMemoryRetriever;
import service.ResponseDecider;
import service.Retriever;
import service.SemanticRetriever;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Scanner;

/**
 * Console entry point for the ConfidenceKnowledgeRetriever application.
 */
public class Main {

    public static final Path DEFAULT_CSV_PATH = Path.of("data/knowledge_base.csv");

    public static void main(String[] args) {
        SemanticRetriever semanticRetriever = new SemanticRetriever();
        Retriever retriever = semanticRetriever.isSemanticAvailable() ? semanticRetriever : new InMemoryRetriever();
        ResponseDecider decider = new ResponseDecider();
        GeminiService gemini = new GeminiService();

        int loadedCount = loadDefaultKnowledgeBase(retriever);

        System.out.println("=== Confidence Knowledge Retriever ===");
        System.out.println("Loaded " + loadedCount + " knowledge base documents.");
        System.out.println("Retriever: " + (semanticRetriever.isSemanticAvailable()
                ? "Semantic Embeddings + Cosine (" + SemanticRetriever.DEFAULT_EMBEDDING_MODEL + ")"
                : "In-Memory Jaccard Similarity"));
        System.out.println("Thresholds: >= 0.75 (Direct) | 0.40 - 0.74 (Low confidence) | < 0.40 (Unknown)");
        System.out.println("Gemini RAG: " + (gemini.isConfigured() ? "enabled (" + gemini.getModel() + ")" : "unconfigured (deterministic mode)"));

        try (Scanner scanner = new Scanner(System.in)) {
            while (true) {
                System.out.print("\nEnter your question (or 'exit' to quit): ");
                if (!scanner.hasNextLine()) {
                    break;
                }
                String input = scanner.nextLine();
                if (input.trim().equalsIgnoreCase("exit") || input.trim().equalsIgnoreCase("quit")) {
                    System.out.println("Goodbye!");
                    break;
                }

                try {
                    Query query = new Query(input);
                    List<Result> results = retriever.retrieve(query);
                    String decision = decider.decide(results);

                    if (results.isEmpty()) {
                        System.out.printf("Score: 0.00 | Decision: %s%n", decision);
                    } else {
                        Result top = results.get(0);
                        System.out.printf("Matched: [%s] %s%n",
                                top.getDocument().getId(), top.getDocument().getTitle());
                        System.out.printf("Score: %.2f | Decision: %s%n", top.getScore(), decision);
                    }

                    if (gemini.isConfigured()) {
                        GeminiService.GenerationResult ai = gemini.generateGroundedAnswer(query, results);
                        System.out.printf("Gemini AI [%s]: %s%n", ai.status(), ai.text());
                    }
                } catch (EmptyQueryException | KnowledgeBaseEmptyException e) {
                    System.out.println("Error: " + e.getMessage());
                }
            }
        }
    }

    /**
     * Loads documents from data/knowledge_base.csv when available, falling back to built-in samples.
     */
    public static int loadDefaultKnowledgeBase(Retriever retriever) {
        try {
            int loaded = DocumentLoader.loadFromCsv(DEFAULT_CSV_PATH, retriever);
            if (loaded > 0) {
                return loaded;
            }
        } catch (IOException ignored) {
            // Fall back to built-in sample documents if CSV cannot be read.
        }
        return loadSampleDocuments(retriever);
    }

    /**
     * Populates the retriever with 12 built-in sample Java Q&A documents.
     */
    public static int loadSampleDocuments(Retriever retriever) {
        List<Document> samples = List.of(
                new Document(
                        "DOC-01",
                        "What is JVM in Java",
                        "java virtual machine executes compiled bytecode",
                        "JVM (Java Virtual Machine) is an abstract machine that executes compiled Java bytecode on any platform."
                ),
                new Document(
                        "DOC-02",
                        "What is polymorphism in Java",
                        "java polymorphism method overriding overloading runtime",
                        "Polymorphism allows objects of different classes to be treated through a common parent type, using method overloading and overriding."
                ),
                new Document(
                        "DOC-03",
                        "What is inheritance in Java",
                        "java inheritance extends superclass subclass reuse",
                        "Inheritance enables a subclass to acquire fields and methods from a superclass using the extends keyword."
                ),
                new Document(
                        "DOC-04",
                        "What is encapsulation in Java",
                        "java encapsulation private fields getters setters",
                        "Encapsulation bundles data and methods together in a class while restricting direct field access via private modifiers and getters/setters."
                ),
                new Document(
                        "DOC-05",
                        "What is abstraction in Java",
                        "java abstraction abstract class interface hiding",
                        "Abstraction hides implementation details and exposes only essential behavior through abstract classes and interfaces."
                ),
                new Document(
                        "DOC-06",
                        "Difference between interface and abstract class",
                        "java interface abstract class multiple inheritance",
                        "Interfaces define contracts supporting multiple implementations, whereas abstract classes can hold instance state and constructors for single inheritance."
                ),
                new Document(
                        "DOC-07",
                        "Difference between ArrayList and HashMap",
                        "java arraylist hashmap list key value",
                        "ArrayList stores an ordered index-based collection of elements, while HashMap stores key-value pairs for fast O(1) average lookup by key."
                ),
                new Document(
                        "DOC-08",
                        "What is exception handling in Java",
                        "java exception handling try catch finally",
                        "Exception handling manages runtime errors gracefully using try, catch, finally, throw, and throws blocks."
                ),
                new Document(
                        "DOC-09",
                        "What are Java Streams",
                        "java streams filter map sorted pipeline",
                        "Java Streams provide a declarative pipeline API for filtering, transforming, sorting, and collecting data sequences."
                ),
                new Document(
                        "DOC-10",
                        "What is garbage collection in Java",
                        "java garbage collection heap memory cleanup",
                        "Garbage collection automatically reclaims heap memory occupied by unreachable objects so developers do not free memory manually."
                ),
                new Document(
                        "DOC-11",
                        "Difference between String and StringBuilder",
                        "java string immutable stringbuilder mutable concatenation",
                        "String is immutable, creating new objects on modification, whereas StringBuilder is mutable and efficient for repeated string concatenation."
                ),
                new Document(
                        "DOC-12",
                        "What is multithreading in Java",
                        "java multithreading thread concurrency runnable executor",
                        "Multithreading lets a Java program execute multiple threads concurrently to improve responsiveness and CPU utilization."
                )
        );

        samples.forEach(retriever::addDocument);
        return samples.size();
    }
}
