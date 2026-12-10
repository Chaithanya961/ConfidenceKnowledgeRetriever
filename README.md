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

1. Open a **new** terminal (so your updated `PATH` is loaded) and navigate to the project root:

   ```powershell
   cd c:\Mtech\Internship-project\ConfidenceKnowledgeRetriever
   javac -version
   java -version
   ```

   > **Note:** If `javac` or `java` is not recognized in an older terminal window, open a fresh terminal or invoke `"C:\Program Files\JetBrains\PyCharm 2024.3\jbr\bin\javac.exe"` and `"C:\Program Files\JetBrains\PyCharm 2024.3\jbr\bin\java.exe"` directly.

2. **Compile and run in Windows PowerShell:**

   ```powershell
   New-Item -ItemType Directory -Force -Path out | Out-Null
   javac -d out (Get-ChildItem -Path src, test -Recurse -Filter *.java).FullName

   # Run the automated test suite (requires -ea to enable Java assertions)
   java -ea -cp out KnowledgeRetrieverTest

   # Run the interactive console application
   java -cp out main.Main
   ```

3. **Compile and run in Command Prompt (`cmd`) or Bash / macOS / Linux:**

   ```cmd
   mkdir out
   javac -d out src/exception/*.java src/model/*.java src/service/*.java src/main/*.java test/*.java
   java -ea -cp out KnowledgeRetrieverTest
   java -cp out main.Main
   ```

4. **Run from an IDE (VS Code / IntelliJ IDEA / Eclipse):**
   - Open the `ConfidenceKnowledgeRetriever` folder as your project root.
   - Ensure `src` is configured as the Sources Root and the project SDK is JDK 17 or 21.
   - Run `main.Main`.

### Example Queries

- **Exact match (`>= 0.75`):** `What is JVM in Java?` -> Score `1.00` (direct answer)
- **Partial/vague match (`0.40 - 0.74`):** `polymorphism in java` -> Score `0.60` (`Low confidence: ...`)
- **Unrelated query (`< 0.40`):** `What is the cafeteria lunch menu today?` -> Score `0.20` (`I don't know.`)
- **Blank input:** Throws and catches `EmptyQueryException` cleanly inside the prompt loop.
