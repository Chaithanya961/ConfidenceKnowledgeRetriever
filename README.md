# ConfidenceKnowledgeRetriever

A modular Java console application that retrieves Q&A documents from an in-memory knowledge base, scores relevance using Jaccard similarity, ranks matches with Java Streams, and routes responses through a confidence-threshold decision engine.

## Architecture & Package Layout

```text
ConfidenceKnowledgeRetriever/
├── src/
│   ├── exception/
│   │   ├── EmptyQueryException.java          # Thrown on null, blank, or punctuation-only queries
│   │   └── KnowledgeBaseEmptyException.java  # Thrown when querying with 0 loaded documents
│   ├── model/
│   │   ├── Document.java                     # Knowledge base entry (id, title, content, answer)
│   │   ├── Query.java                        # User query with lowercase/punctuation normalization
│   │   └── Result.java                       # Matched Document + confidenceScore (0.0 - 1.0)
│   ├── service/
│   │   ├── Retriever.java                    # Strategy interface (addDocument, retrieve)
│   │   ├── InMemoryRetriever.java            # ArrayList + HashMap storage & Jaccard scoring
│   │   └── ResponseDecider.java              # Threshold-based response decision engine
│   └── main/
│       └── Main.java                         # Console Scanner loop & 12 sample Java Q&As
└── test/
    └── KnowledgeRetrieverTest.java           # Assertion-based unit & integration tests
```

### Design Highlights

- **Pluggable Retrieval (`Retriever`):** `Main` depends only on the `Retriever` interface, allowing `InMemoryRetriever` to be swapped later for file-backed loaders (`.csv`/`.txt`) or TF-IDF/Cosine retrievers without modifying the console application.
- **Storage (`InMemoryRetriever`):** Uses an `ArrayList<Document>` for Stream-based scoring and a `HashMap<String, Document>` for $O(1)$ ID lookups via `findById(String id)`.
- **Similarity Scoring:** Tokenizes text to lowercase alphanumeric words and computes Jaccard Similarity:
  $$\text{Jaccard}(A, B) = \frac{|A \cap B|}{|A \cup B|}$$
  Each document is scored against both its `title` and `content` tokens, taking the higher score in `[0.0, 1.0]`.
- **Stream Ranking:** Filters out `0.0` scores and sorts remaining `Result` objects in descending order using `Comparator.comparingDouble(Result::getScore).reversed()`.

## Confidence Threshold Rules (`ResponseDecider`)

| Confidence Score | Decision Behavior |
| --- | --- |
| `score >= 0.75` | Returns the direct `answer` |
| `0.40 <= score < 0.75` | Returns `"Low confidence: " + answer` |
| `score < 0.40` (or no matches) | Returns `"I don't know."` |

## Prerequisites

- **JDK 17 or JDK 21** (`javac` and `java`)
- Optional IDE: IntelliJ IDEA Community Edition, Eclipse, or VS Code with the Extension Pack for Java

## Build & Run

From the `ConfidenceKnowledgeRetriever` directory:

```powershell
# Compile source and tests
New-Item -ItemType Directory -Force -Path out | Out-Null
$files = Get-ChildItem -Path src, test -Recurse -Filter *.java | Select-Object -ExpandProperty FullName
javac -d out $files

# Run the automated test suite (requires -ea to enable Java assertions)
java -ea -cp out KnowledgeRetrieverTest

# Run the interactive console application
java -cp out main.Main
```

### Example Queries

- **Exact match (`>= 0.75`):** `What is JVM in Java?` -> Score `1.00` (direct answer)
- **Partial/vague match (`0.40 - 0.74`):** `polymorphism in java` -> Score `0.60` (`Low confidence: ...`)
- **Unrelated query (`< 0.40`):** `What is the cafeteria lunch menu today?` -> Score `0.20` (`I don't know.`)
- **Blank input:** Throws and catches `EmptyQueryException` cleanly inside the prompt loop.
