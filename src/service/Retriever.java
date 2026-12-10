package service;

import exception.EmptyQueryException;
import exception.KnowledgeBaseEmptyException;
import model.Document;
import model.Query;
import model.Result;

import java.util.List;

/**
 * Contract for knowledge base storage and similarity-based document retrieval.
 */
public interface Retriever {

    /**
     * Adds or updates a document in the knowledge base.
     */
    void addDocument(Document doc);

    /**
     * Retrieves matching documents ranked by descending confidence score.
     */
    List<Result> retrieve(Query query) throws EmptyQueryException, KnowledgeBaseEmptyException;
}
