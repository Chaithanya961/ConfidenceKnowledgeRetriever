# ConfidenceKnowledgeRetriever

A modular Java console application that retrieves Q&A documents from an in-memory knowledge base, scores relevance using Jaccard similarity, ranks matches with Java Streams, and routes responses through a confidence-threshold decision engine.

## Architecture & Package Layout

```text
ConfidenceKnowledgeRetriever/
├── data/
│   └── knowledge_base.csv                    # 500 Q&A documents loaded at startup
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
│   │   ├── SemanticRetriever.java            # Gemini embeddings + calibrated Cosine Similarity
│   │   ├── DocumentLoader.java               # CSV and pipe-delimited TXT loader/persistence
│   │   ├── ResponseDecider.java              # Threshold-based response decision engine
│   │   ├── GeminiService.java                # Confidence-gated Gemini RAG + General Fallback
│   │   └── EnvConfig.java                    # Loads GEMINI_API_KEY from env or .env
│   ├── main/
│   │   └── Main.java                         # Console Scanner loop & 12 sample Java Q&As
│   └── web/
│       ├── WebServer.java                    # Local HTTP server (http://localhost:8080 / 8090)
│       ├── WebPages.java                     # 4 interactive & layman-friendly HTML pages
│       ├── WebLayout.java                    # Shared navigation & responsive dark theme
│       └── JsonUtil.java                     # Zero-dependency JSON helper
└── test/
    └── KnowledgeRetrieverTest.java           # Assertion-based unit & integration tests
```

### Design Highlights

- **Pluggable Retrieval (`Retriever`):** `Main` and `WebServer` depend on the `Retriever` interface, supporting both `InMemoryRetriever` (Jaccard word overlap) and `SemanticRetriever` (`gemini-embedding-001` embeddings + calibrated Cosine Similarity).
- **File-Based Knowledge Base (`DocumentLoader`):** Loads 500 Q&A documents from `data/knowledge_base.csv` (and supports `.txt` pipe-delimited files), falling back to built-in samples if the file is absent.
- **Disk Embedding Cache (`SemanticRetriever`):** Persists precomputed `gemini-embedding-001` vectors to `data/embeddings.cache` (gitignored) so subsequent startups load all 500 vectors immediately.
- **Storage (`InMemoryRetriever`):** Uses an `ArrayList<Document>` for Stream-based scoring and a `HashMap<String, Document>` for $O(1)$ ID lookups via `findById(String id)`.
- **Similarity Scoring:** Supports both **Jaccard Similarity** ($\frac{|A \cap B|}{|A \cup B|}$ across normalized tokens) and **Cosine Similarity** on Gemini text embeddings (matching paraphrased questions even without exact word overlap).
- **Confidence-Gated Gemini RAG & Fallback:** Grounded answers use `gemini-3.5-flash-lite` above `0.40`; below `0.40`, Strict RAG blocks AI to prevent hallucination, with an optional UI toggle for General Gemini Fallback.
- **Stream Ranking:** Filters out `0.0` scores and sorts remaining `Result` objects in descending order using `Comparator.comparingDouble(Result::getScore).reversed()`.

## Confidence Threshold Rules (`ResponseDecider`)

| Confidence Score | Decision Behavior |
| --- | --- |
| `score >= 0.75` | Returns the direct `answer` |
| `0.40 <= score < 0.75` | Returns `"Low confidence: " + answer` |
| `score < 0.40` (or no matches) | Returns `"I don't know."` |

## Prerequisites

- **JDK 17 or JDK 21** (`javac` and `java`)
- Optional Gemini AI RAG mode: copy `.env.example` to `.env` (gitignored) and set `GEMINI_API_KEY` and `GEMINI_MODEL` (defaults to `gemini-3.5-flash-lite`)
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

   # Run the local website (http://localhost:8080)
   java -cp out web.WebServer

   # Or run the interactive console application
   java -cp out main.Main
   ```

3. **Compile and run in Command Prompt (`cmd`) or Bash / macOS / Linux:**

   ```cmd
   mkdir out
   javac -d out src/exception/*.java src/model/*.java src/service/*.java src/main/*.java src/web/*.java test/*.java
   java -ea -cp out KnowledgeRetrieverTest
   java -cp out web.WebServer
   ```

4. **Local Web Pages (when running `web.WebServer`):**
   - `http://localhost:8080/` — Ask & Test (live confidence meter, cleaned tokens, ranked matches)
   - `http://localhost:8080/how-it-works` — Plain-English guide to how retrieval works
   - `http://localhost:8080/scoring` — Jaccard similarity & threshold explorer with interactive calculator
   - `http://localhost:8080/knowledge-base` — Live Q&A cards, add-document form, and code architecture map

4. **Run from an IDE (VS Code / IntelliJ IDEA / Eclipse):**
   - Open the `ConfidenceKnowledgeRetriever` folder as your project root.
   - Ensure `src` is configured as the Sources Root and the project SDK is JDK 17 or 21.
   - Run `main.Main`.

### Example Queries

- **Exact match (`>= 0.75`):** `What is JVM in Java?` -> Score `1.00` (direct answer)
- **Partial/vague match (`0.40 - 0.74`):** `polymorphism in java` -> Score `0.60` (`Low confidence: ...`)
- **Unrelated query (`< 0.40`):** `What is the cafeteria lunch menu today?` -> Score `0.20` (`I don't know.`)
- **Blank input:** Throws and catches `EmptyQueryException` cleanly inside the prompt loop.
