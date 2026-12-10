package service;

import exception.EmptyQueryException;
import exception.KnowledgeBaseEmptyException;
import model.Document;
import model.Query;
import model.Result;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * In-memory implementation of {@link Retriever} backed by an ArrayList and HashMap index,
 * scoring query relevance via Jaccard similarity.
 */
public class InMemoryRetriever implements Retriever {

    private final List<Document> documents = new ArrayList<>();
    private final Map<String, Document> documentIndex = new HashMap<>();

    @Override
    public void addDocument(Document doc) {
        Objects.requireNonNull(doc, "Document must not be null.");
        if (documentIndex.containsKey(doc.getId())) {
            documents.removeIf(existing -> existing.getId().equals(doc.getId()));
        }
        documents.add(doc);
        documentIndex.put(doc.getId(), doc);
    }

    /**
     * Looks up a document by its unique ID in O(1) average time.
     */
    public Optional<Document> findById(String id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(documentIndex.get(id));
    }

    /**
     * Returns the number of documents currently stored in the knowledge base.
     */
    public int size() {
        return documents.size();
    }

    /**
     * Returns an unmodifiable snapshot of all stored documents in insertion order.
     */
    public List<Document> getAllDocuments() {
        return List.copyOf(documents);
    }

    @Override
    public List<Result> retrieve(Query query) throws EmptyQueryException, KnowledgeBaseEmptyException {
        if (documents.isEmpty()) {
            throw new KnowledgeBaseEmptyException("Knowledge base is empty. Add documents before querying.");
        }
        if (query == null || query.getRawText() == null || query.getRawText().isBlank()) {
            throw new EmptyQueryException("Query cannot be null or blank.");
        }

        List<String> queryTokens = query.tokenize();
        if (queryTokens.isEmpty()) {
            throw new EmptyQueryException("Query must contain at least one alphanumeric word.");
        }

        return documents.stream()
                .map(doc -> new Result(doc, scoreDocument(queryTokens, doc)))
                .filter(result -> result.getScore() > 0.0)
                .sorted(Comparator.comparingDouble(Result::getScore).reversed())
                .toList();
    }

    /**
     * Computes Jaccard similarity against both the document title and content, returning the stronger match.
     */
    private double scoreDocument(List<String> queryTokens, Document doc) {
        double titleScore = calculateJaccardSimilarity(queryTokens, Query.tokenize(doc.getTitle()));
        double contentScore = calculateJaccardSimilarity(queryTokens, Query.tokenize(doc.getContent()));
        return Math.max(titleScore, contentScore);
    }

    /**
     * Computes Jaccard similarity (|A ∩ B| / |A ∪ B|) between two token lists in [0.0, 1.0].
     */
    public double calculateJaccardSimilarity(List<String> tokensA, List<String> tokensB) {
        if (tokensA == null || tokensB == null || tokensA.isEmpty() || tokensB.isEmpty()) {
            return 0.0;
        }
        Set<String> setA = new HashSet<>(tokensA);
        Set<String> setB = new HashSet<>(tokensB);

        long intersectionCount = setA.stream()
                .filter(setB::contains)
                .count();

        if (intersectionCount == 0) {
            return 0.0;
        }

        int unionSize = setA.size() + setB.size() - (int) intersectionCount;
        return (double) intersectionCount / unionSize;
    }
}
