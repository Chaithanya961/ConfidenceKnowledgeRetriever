package web;

/**
 * Renders the visual explanation pages (/how-it-works, /scoring, /knowledge-base) with interactive SVG charts.
 */
public final class WebGuidePages {

    private WebGuidePages() {
    }

    /**
     * Page 2 (/how-it-works): Interactive 6-stage SVG pipeline & hallucination-guardrail visual comparison.
     */
    public static String howItWorksPage() {
        String body = """
                <h1>How It Works — Visual Pipeline</h1>
                <p class="lead">
                    No complex jargon. Think of this system as an <strong>honest librarian</strong> who measures confidence
                    before speaking—and refuses to guess when evidence is weak.
                </p>

                <div class="card">
                    <h2>Interactive 6-Stage Pipeline (Click Any Stage)</h2>
                    <p style="color:var(--muted); font-size:0.9rem; margin-top:0;">
                        Follow what happens from the moment you press Enter until an answer appears:
                    </p>
                    <svg viewBox="0 0 960 120" style="width:100%; height:auto; margin:8px 0 14px;">
                        <defs>
                            <marker id="arrow" viewBox="0 0 10 10" refX="8" refY="5" markerWidth="6" markerHeight="6" orient="auto-start-reverse">
                                <path d="M 0 1 L 10 5 L 0 9 z" fill="#38bdf8"/>
                            </marker>
                        </defs>
                        <g class="pipe-node" data-step="1" style="cursor:pointer;">
                            <rect x="8" y="20" width="136" height="72" rx="12" fill="rgba(56,189,248,0.14)" stroke="#38bdf8" stroke-width="1.5"/>
                            <text x="76" y="48" text-anchor="middle" fill="#7dd3fc" font-size="11" font-weight="700">1. QUERY</text>
                            <text x="76" y="68" text-anchor="middle" fill="#f8fafc" font-size="12">User Input</text>
                        </g>
                        <line x1="146" y1="56" x2="168" y2="56" stroke="#38bdf8" stroke-width="2" marker-end="url(#arrow)"/>

                        <g class="pipe-node" data-step="2" style="cursor:pointer;">
                            <rect x="172" y="20" width="136" height="72" rx="12" fill="rgba(56,189,248,0.14)" stroke="#38bdf8" stroke-width="1.5"/>
                            <text x="240" y="48" text-anchor="middle" fill="#7dd3fc" font-size="11" font-weight="700">2. NORMALIZE</text>
                            <text x="240" y="68" text-anchor="middle" fill="#f8fafc" font-size="12">Clean Tokens</text>
                        </g>
                        <line x1="310" y1="56" x2="332" y2="56" stroke="#38bdf8" stroke-width="2" marker-end="url(#arrow)"/>

                        <g class="pipe-node" data-step="3" style="cursor:pointer;">
                            <rect x="336" y="20" width="136" height="72" rx="12" fill="rgba(129,140,248,0.16)" stroke="#818cf8" stroke-width="1.5"/>
                            <text x="404" y="48" text-anchor="middle" fill="#a5b4fc" font-size="11" font-weight="700">3. SCORE</text>
                            <text x="404" y="68" text-anchor="middle" fill="#f8fafc" font-size="12">Cosine / Jaccard</text>
                        </g>
                        <line x1="474" y1="56" x2="496" y2="56" stroke="#38bdf8" stroke-width="2" marker-end="url(#arrow)"/>

                        <g class="pipe-node" data-step="4" style="cursor:pointer;">
                            <rect x="500" y="20" width="136" height="72" rx="12" fill="rgba(129,140,248,0.16)" stroke="#818cf8" stroke-width="1.5"/>
                            <text x="568" y="48" text-anchor="middle" fill="#a5b4fc" font-size="11" font-weight="700">4. STREAM RANK</text>
                            <text x="568" y="68" text-anchor="middle" fill="#f8fafc" font-size="12">Sort Top-Down</text>
                        </g>
                        <line x1="638" y1="56" x2="660" y2="56" stroke="#38bdf8" stroke-width="2" marker-end="url(#arrow)"/>

                        <g class="pipe-node" data-step="5" style="cursor:pointer;">
                            <rect x="664" y="20" width="136" height="72" rx="12" fill="rgba(245,158,11,0.16)" stroke="#f59e0b" stroke-width="1.5"/>
                            <text x="732" y="48" text-anchor="middle" fill="#fcd34d" font-size="11" font-weight="700">5. GATE</text>
                            <text x="732" y="68" text-anchor="middle" fill="#f8fafc" font-size="12">40% / 75% Rules</text>
                        </g>
                        <line x1="802" y1="56" x2="824" y2="56" stroke="#38bdf8" stroke-width="2" marker-end="url(#arrow)"/>

                        <g class="pipe-node" data-step="6" style="cursor:pointer;">
                            <rect x="828" y="20" width="124" height="72" rx="12" fill="rgba(34,197,94,0.16)" stroke="#22c55e" stroke-width="1.5"/>
                            <text x="890" y="48" text-anchor="middle" fill="#86efac" font-size="11" font-weight="700">6. GEMINI AI</text>
                            <text x="890" y="68" text-anchor="middle" fill="#f8fafc" font-size="12">Grounded Reply</text>
                        </g>
                    </svg>
                    <div id="pipe-detail" class="step-box" style="border-color:rgba(56,189,248,0.4);">
                        <strong style="color:var(--accent);">Tip:</strong> Click any stage box above to inspect what happens inside that step!
                    </div>
                </div>

                <div class="grid-2">
                    <div class="card">
                        <h2>Why Gate AI? (Standard Bot vs. Our System)</h2>
                        <p style="color:var(--muted); font-size:0.9rem;">
                            Compare how a standard LLM behaves when no verified document matches versus a Confidence-Gated RAG system:
                        </p>
                        <div class="bar-row">
                            <div class="bar-head"><span><strong>Standard Chatbot</strong> (Always generates, even at 5% match)</span><span style="color:var(--red);">High Hallucination Risk</span></div>
                            <div class="bar-track"><div class="bar-value" style="width:92%; background:linear-gradient(90deg,#f59e0b,#f43f5e);"></div></div>
                        </div>
                        <div class="bar-row">
                            <div class="bar-head"><span><strong>Strict RAG Mode</strong> (Blocks Gemini below 40% match)</span><span style="color:var(--green);">Grounded Only</span></div>
                            <div class="bar-track"><div class="bar-value" style="width:15%; background:#22c55e;"></div></div>
                        </div>
                        <div class="grid-3" style="margin-top:16px;">
                            <div class="step-box"><span class="badge badge-high">&ge; 75%</span><p style="font-size:0.86rem; margin:8px 0 0;">Direct verified answer + grounded AI summary.</p></div>
                            <div class="step-box"><span class="badge badge-low">40%–74%</span><p style="font-size:0.86rem; margin:8px 0 0;">Prefixed with <code>Low confidence:</code> warning.</p></div>
                            <div class="step-box"><span class="badge badge-unknown">&lt; 40%</span><p style="font-size:0.86rem; margin:8px 0 0;">Says <code>I don't know.</code> (or optional fallback).</p></div>
                        </div>
                    </div>

                    <div class="card">
                        <h2>Two Search Engines + Two Safety Guards</h2>
                        <div class="step-box" style="margin-bottom:12px;">
                            <h3>Semantic Embeddings vs. Exact-Word Jaccard</h3>
                            <p style="color:var(--muted); font-size:0.9rem; margin:0;">
                                <strong>Jaccard</strong> counts identical words (fast, offline, strict).
                                <strong>Semantic Embeddings</strong> convert sentences into meaning vectors via <code>gemini-embedding-001</code>
                                so synonyms like <em>"clean up unused RAM"</em> match <em>"garbage collection"</em>!
                            </p>
                        </div>
                        <div class="step-box" style="margin-bottom:12px;">
                            <h3><code>EmptyQueryException</code> (Blank Input Guard)</h3>
                            <p style="color:var(--muted); font-size:0.9rem; margin:0;">
                                Submitting spaces or <code>"???"</code> throws a clean validation error instead of wasting searches.
                            </p>
                        </div>
                        <div class="step-box">
                            <h3><code>KnowledgeBaseEmptyException</code> (Empty Shelf Guard)</h3>
                            <p style="color:var(--muted); font-size:0.9rem; margin:0;">
                                If zero documents are loaded, retrieval stops immediately with a clear diagnostic message.
                            </p>
                        </div>
                    </div>
                </div>

                <script>
                (function() {
                    const details = {
                        '1': '<strong>Stage 1 · Query:</strong> Captures your raw question string inside a <code>Query</code> object. Null or blank inputs are flagged immediately.',
                        '2': '<strong>Stage 2 · Normalize:</strong> Lowercases text, strips punctuation (like ? and !), and splits words into clean tokens so "Java?" matches "java".',
                        '3': '<strong>Stage 3 · Score:</strong> Compares your question against all 500+ cards using either Semantic Cosine Similarity (meaning) or Jaccard Similarity (exact words).',
                        '4': '<strong>Stage 4 · Stream Rank:</strong> Filters out 0.00 matches and sorts remaining <code>Result</code> cards descending via Java Streams.',
                        '5': '<strong>Stage 5 · Confidence Gate:</strong> <code>ResponseDecider</code> checks the #1 score against 0.75 and 0.40 thresholds to choose Direct, Low Confidence, or Unknown.',
                        '6': '<strong>Stage 6 · Gemini AI:</strong> If confidence &ge; 40%, <code>gemini-3.5-flash-lite</code> summarizes the retrieved cards cleanly. Below 40%, Strict RAG blocks AI to prevent hallucinations.'
                    };
                    const box = document.getElementById('pipe-detail');
                    document.querySelectorAll('.pipe-node').forEach(node => {
                        node.addEventListener('click', () => {
                            box.innerHTML = details[node.getAttribute('data-step')] || '';
                        });
                    });
                })();
                </script>
                """;
        return WebLayout.render("/how-it-works", "How It Works", body);
    }

    /**
     * Page 3 (/scoring): Live interactive Venn Diagram (Jaccard) and 2D Vector Angle Visualizer (Cosine).
     */
    public static String scoringPage() {
        String body = """
                <h1>Scoring &amp; Threshold Math — Visually</h1>
                <p class="lead">
                    See exactly how words and meaning vectors turn into confidence percentages between <code>0%</code> and <code>100%</code>.
                    Play with both live calculators below!
                </p>

                <div class="card">
                    <h2>1. Live Jaccard Similarity &amp; Venn Diagram</h2>
                    <p style="color:var(--muted); margin-top:0;">
                        Jaccard asks: <em>"Out of all unique words across both texts, what fraction appear in BOTH?"</em>
                    </p>
                    <div class="grid-2">
                        <div>
                            <label for="sim-a" style="display:block; font-weight:600; margin-bottom:6px;">Your Question (Set A)</label>
                            <input id="sim-a" type="text" value="polymorphism in java">
                        </div>
                        <div>
                            <label for="sim-b" style="display:block; font-weight:600; margin-bottom:6px;">Document Title or Content (Set B)</label>
                            <input id="sim-b" type="text" value="What is polymorphism in Java">
                        </div>
                    </div>

                    <div class="grid-hero" style="margin-top:18px; align-items:center;">
                        <div class="step-box" style="text-align:center;">
                            <svg id="venn-svg" viewBox="0 0 280 160" style="width:100%; max-width:280px;">
                                <circle cx="102" cy="82" r="58" fill="rgba(56,189,248,0.22)" stroke="#38bdf8" stroke-width="2"/>
                                <circle cx="178" cy="82" r="58" fill="rgba(129,140,248,0.22)" stroke="#818cf8" stroke-width="2"/>
                                <text x="72" y="78" text-anchor="middle" fill="#7dd3fc" font-size="22" font-weight="800" id="venn-only-a">0</text>
                                <text x="72" y="96" text-anchor="middle" fill="#94a3b8" font-size="10">Only A</text>
                                <text x="140" y="78" text-anchor="middle" fill="#4ade80" font-size="24" font-weight="800" id="venn-shared">3</text>
                                <text x="140" y="96" text-anchor="middle" fill="#86efac" font-size="10" font-weight="700">Shared</text>
                                <text x="208" y="78" text-anchor="middle" fill="#a5b4fc" font-size="22" font-weight="800" id="venn-only-b">2</text>
                                <text x="208" y="96" text-anchor="middle" fill="#94a3b8" font-size="10">Only B</text>
                            </svg>
                        </div>
                        <div id="sim-output" class="step-box"></div>
                    </div>
                </div>

                <div class="card">
                    <h2>2. Interactive Cosine Similarity Angle Visualizer</h2>
                    <p style="color:var(--muted); margin-top:0;">
                        Semantic Embeddings represent sentences as arrows (vectors) in space. Drag the angle slider to see how
                        smaller angles mean closer meaning and higher Cosine Similarity:
                    </p>
                    <div class="grid-hero" style="align-items:center;">
                        <div class="step-box" style="text-align:center;">
                            <svg viewBox="0 0 220 170" style="width:100%; max-width:230px;">
                                <line x1="30" y1="140" x2="200" y2="140" stroke="#334155" stroke-width="1.5"/>
                                <line x1="30" y1="140" x2="30" y2="15" stroke="#334155" stroke-width="1.5"/>
                                <!-- Document fixed vector at 10 deg -->
                                <line x1="30" y1="140" x2="178" y2="114" stroke="#818cf8" stroke-width="3.5" stroke-linecap="round"/>
                                <text x="182" y="114" fill="#a5b4fc" font-size="11" font-weight="700">Doc</text>
                                <!-- Query dynamic vector -->
                                <line id="cos-query-vec" x1="30" y1="140" x2="155" y2="62" stroke="#38bdf8" stroke-width="3.5" stroke-linecap="round"/>
                                <text id="cos-query-lbl" x="158" y="58" fill="#7dd3fc" font-size="11" font-weight="700">Query</text>
                                <circle cx="30" cy="140" r="4" fill="#f8fafc"/>
                            </svg>
                        </div>
                        <div class="step-box">
                            <label for="angle-slider" style="display:flex; justify-content:space-between; font-weight:600; margin-bottom:8px;">
                                <span>Angle Between Question &amp; Document (&theta;)</span>
                                <span id="angle-val" style="color:var(--accent);">28&deg;</span>
                            </label>
                            <input id="angle-slider" type="range" min="0" max="90" value="28">
                            <div id="cos-readout" style="margin-top:14px;"></div>
                        </div>
                    </div>
                </div>

                <div class="card">
                    <h2>Threshold Decision Zones</h2>
                    <table>
                        <thead>
                            <tr><th>Score Range</th><th>Zone</th><th>Behavior</th></tr>
                        </thead>
                        <tbody>
                            <tr><td><code>0.75 – 1.00</code></td><td><span class="badge badge-high">High Confidence</span></td><td>Returns the direct answer cleanly.</td></tr>
                            <tr><td><code>0.40 – 0.74</code></td><td><span class="badge badge-low">Low Confidence</span></td><td>Returns <code>"Low confidence: " + answer</code>.</td></tr>
                            <tr><td><code>0.00 – 0.39</code></td><td><span class="badge badge-unknown">Unknown</span></td><td>Returns <code>"I don't know."</code> and blocks AI in Strict mode.</td></tr>
                        </tbody>
                    </table>
                </div>

                <script>
                (function() {
                    const inputA = document.getElementById('sim-a');
                    const inputB = document.getElementById('sim-b');
                    const out = document.getElementById('sim-output');
                    const onlyAEl = document.getElementById('venn-only-a');
                    const sharedEl = document.getElementById('venn-shared');
                    const onlyBEl = document.getElementById('venn-only-b');

                    function tokenize(text) {
                        const cleaned = text.toLowerCase().replace(/[^a-z0-9\\s]/g, ' ').trim();
                        return cleaned ? cleaned.split(/\\s+/).filter(Boolean) : [];
                    }
                    function esc(str) {
                        return String(str).replace(/[&<>"']/g, s => ({
                            '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
                        }[s]));
                    }

                    function updateVenn() {
                        const setA = new Set(tokenize(inputA.value));
                        const setB = new Set(tokenize(inputB.value));
                        const shared = [...setA].filter(w => setB.has(w));
                        const union = new Set([...setA, ...setB]);
                        const score = union.size === 0 ? 0 : shared.length / union.size;
                        const pct = Math.round(score * 100);

                        onlyAEl.textContent = String(setA.size - shared.length);
                        sharedEl.textContent = String(shared.length);
                        onlyBEl.textContent = String(setB.size - shared.length);

                        const badge = score >= 0.75
                            ? '<span class="badge badge-high">Direct Answer (&ge; 75%)</span>'
                            : (score >= 0.40
                                ? '<span class="badge badge-low">Low Confidence (40%–74%)</span>'
                                : '<span class="badge badge-unknown">I don\\'t know. (&lt; 40%)</span>');

                        out.innerHTML =
                            '<div style="display:flex; justify-content:space-between; align-items:center; flex-wrap:wrap; gap:8px;">'
                            + '<div><strong>Jaccard:</strong> ' + shared.length + ' shared &divide; ' + union.size + ' unique = <strong>'
                            + score.toFixed(2) + ' (' + pct + '%)</strong></div>' + badge + '</div>'
                            + '<div style="margin-top:12px;"><strong>Union words (shared highlighted):</strong><div style="margin-top:6px;">'
                            + (union.size ? [...union].map(w =>
                                '<span class="pill ' + (shared.includes(w) ? 'pill-match' : '') + '">' + esc(w) + '</span>'
                              ).join('') : '<span style="color:var(--muted);">None</span>')
                            + '</div></div>';
                    }

                    inputA.addEventListener('input', updateVenn);
                    inputB.addEventListener('input', updateVenn);
                    updateVenn();

                    const slider = document.getElementById('angle-slider');
                    const angleVal = document.getElementById('angle-val');
                    const qVec = document.getElementById('cos-query-vec');
                    const qLbl = document.getElementById('cos-query-lbl');
                    const cosReadout = document.getElementById('cos-readout');

                    function updateCosine() {
                        const deg = Number(slider.value);
                        angleVal.innerHTML = deg + '&deg;';
                        const docAngleDeg = 10;
                        const totalRad = (docAngleDeg + deg) * Math.PI / 180;
                        const len = 148;
                        const x = 30 + len * Math.cos(totalRad);
                        const y = 140 - len * Math.sin(totalRad);
                        qVec.setAttribute('x2', x.toFixed(1));
                        qVec.setAttribute('y2', y.toFixed(1));
                        qLbl.setAttribute('x', (x + 4).toFixed(1));
                        qLbl.setAttribute('y', (y - 4).toFixed(1));

                        const cosVal = Math.cos(deg * Math.PI / 180);
                        const calibrated = Math.max(0, Math.min(1, (cosVal - 0.52) / 0.30));
                        const calPct = Math.round(calibrated * 100);
                        const zone = calibrated >= 0.75
                            ? '<span class="badge badge-high">High Confidence</span>'
                            : (calibrated >= 0.40 ? '<span class="badge badge-low">Low Confidence</span>' : '<span class="badge badge-unknown">Unknown</span>');

                        cosReadout.innerHTML =
                            '<div style="display:flex; justify-content:space-between; align-items:center; flex-wrap:wrap; gap:8px;">'
                            + '<div><strong>Raw cos(&theta;):</strong> ' + cosVal.toFixed(3) + ' &rarr; <strong>Calibrated:</strong> ' + calibrated.toFixed(2) + ' (' + calPct + '%)</div>'
                            + zone + '</div>'
                            + '<div class="bar-track" style="margin-top:12px;"><div class="bar-value" style="width:' + calPct + '%; background:'
                            + (calibrated >= 0.75 ? '#22c55e' : (calibrated >= 0.40 ? '#f59e0b' : '#f43f5e')) + ';"></div></div>';
                    }

                    slider.addEventListener('input', updateCosine);
                    updateCosine();
                })();
                </script>
                """;
        return WebLayout.render("/scoring", "Scoring & Math", body);
    }

    /**
     * Page 4 (/knowledge-base): KPI overview, live category distribution chart, architecture map, and 500-card explorer.
     */
    public static String knowledgeBasePage() {
        String body = """
                <h1>Knowledge Base &amp; Topic Analytics</h1>
                <p class="lead">
                    Explore the live topic distribution across all stored Q&amp;A cards, add new questions that persist to CSV,
                    and inspect the Java package architecture.
                </p>

                <div class="kpi-grid">
                    <div class="kpi"><div class="kpi-label">Loaded Documents</div><div class="kpi-num" id="kpi-total">0</div></div>
                    <div class="kpi"><div class="kpi-label">Topic Domains</div><div class="kpi-num">6</div></div>
                    <div class="kpi"><div class="kpi-label">Search Strategies</div><div class="kpi-num">2</div></div>
                    <div class="kpi"><div class="kpi-label">High / Low Gates</div><div class="kpi-num">75% / 40%</div></div>
                </div>

                <div class="grid-2">
                    <div class="card">
                        <h2>Topic Distribution Chart (Live)</h2>
                        <p style="color:var(--muted); font-size:0.88rem; margin-top:0;">
                            Breakdown of all loaded knowledge cards grouped by subject area:
                        </p>
                        <div id="category-chart"></div>
                    </div>

                    <div class="card">
                        <h2>Add a New Q&amp;A Card (Persists to CSV)</h2>
                        <form id="add-doc-form" class="grid-2" style="gap:10px;">
                            <div>
                                <label for="doc-id" style="display:block; font-size:0.84rem; font-weight:600; margin-bottom:4px;">Document ID</label>
                                <input id="doc-id" type="text" placeholder="e.g. DOC-501" required>
                            </div>
                            <div>
                                <label for="doc-title" style="display:block; font-size:0.84rem; font-weight:600; margin-bottom:4px;">Question / Title</label>
                                <input id="doc-title" type="text" placeholder="e.g. What is GraphQL?" required>
                            </div>
                            <div style="grid-column: 1 / -1;">
                                <label for="doc-content" style="display:block; font-size:0.84rem; font-weight:600; margin-bottom:4px;">Search Keywords</label>
                                <input id="doc-content" type="text" placeholder="e.g. graphql schema query api" required>
                            </div>
                            <div style="grid-column: 1 / -1;">
                                <label for="doc-answer" style="display:block; font-size:0.84rem; font-weight:600; margin-bottom:4px;">Answer</label>
                                <input id="doc-answer" type="text" placeholder="Concise accurate answer..." required>
                            </div>
                            <div style="grid-column: 1 / -1; display:flex; align-items:center; gap:12px;">
                                <button type="submit">Add Document</button>
                                <span id="add-status" style="font-size:0.88rem;"></span>
                            </div>
                        </form>
                    </div>
                </div>

                <div class="card">
                    <h2>Java Package Architecture Map</h2>
                    <div class="grid-2">
                        <div class="step-box">
                            <h3><code>model</code> — Data Blueprints</h3>
                            <p style="color:var(--muted); font-size:0.9rem; margin:0;">
                                <code>Document</code> (Q&amp;A card), <code>Query</code> (raw text + word normalizer), and <code>Result</code> (match + confidence score).
                            </p>
                        </div>
                        <div class="step-box">
                            <h3><code>service</code> — Retrieval &amp; AI Engine</h3>
                            <p style="color:var(--muted); font-size:0.9rem; margin:0;">
                                <code>Retriever</code>, <code>InMemoryRetriever</code> (Jaccard), <code>SemanticRetriever</code> (Gemini embeddings + cache),
                                <code>DocumentLoader</code> (CSV/TXT), <code>ResponseDecider</code>, and <code>GeminiService</code>.
                            </p>
                        </div>
                        <div class="step-box">
                            <h3><code>exception</code> — Safety Guards</h3>
                            <p style="color:var(--muted); font-size:0.9rem; margin:0;">
                                <code>EmptyQueryException</code> and <code>KnowledgeBaseEmptyException</code> prevent invalid queries from reaching search.
                            </p>
                        </div>
                        <div class="step-box">
                            <h3><code>main</code> &amp; <code>web</code> — Console &amp; Web UI</h3>
                            <p style="color:var(--muted); font-size:0.9rem; margin:0;">
                                <code>Main</code> drives the CLI app; <code>WebServer</code>, <code>WebHomePage</code>, <code>WebGuidePages</code>, and <code>WebLayout</code> power this dashboard.
                            </p>
                        </div>
                    </div>
                </div>

                <div class="card">
                    <div style="display:flex; justify-content:space-between; align-items:center; flex-wrap:wrap; gap:10px; margin-bottom:12px;">
                        <h2 style="margin:0;">Loaded Documents (<span id="doc-count">0</span>)</h2>
                        <div style="display:flex; gap:8px; align-items:center; flex-wrap:wrap;">
                            <input id="filter-docs" type="text" style="max-width:260px;" placeholder="Filter all 500+ cards...">
                            <button id="toggle-all-btn" type="button" class="chip">Show All</button>
                        </div>
                    </div>
                    <p id="docs-summary" style="color:var(--muted); font-size:0.86rem; margin-top:0;"></p>
                    <div id="docs-list" class="grid-2"></div>
                </div>

                <script>
                (function() {
                    const kpiTotal = document.getElementById('kpi-total');
                    const categoryChart = document.getElementById('category-chart');
                    const docsList = document.getElementById('docs-list');
                    const docCount = document.getElementById('doc-count');
                    const docsSummary = document.getElementById('docs-summary');
                    const filterInput = document.getElementById('filter-docs');
                    const toggleAllBtn = document.getElementById('toggle-all-btn');
                    const addForm = document.getElementById('add-doc-form');
                    const addStatus = document.getElementById('add-status');
                    let allDocs = [];
                    let showAll = false;

                    function esc(str) {
                        return String(str).replace(/[&<>"']/g, s => ({
                            '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
                        }[s]));
                    }

                    function classify(doc) {
                        const text = (doc.title + ' ' + doc.content).toLowerCase();
                        if (/\\b(ai|ml|llm|rag|embedding|cosine|jaccard|transformer|prompt|neural|lora|quantization|nlp|bert|gpt|hallucination|tokenization|gradient)\\b/.test(text)) {
                            return 'AI, ML & Search';
                        }
                        if (/\\b(sql|database|postgres|mongo|nosql|index|acid|sharding|replication|mvcc|transaction|join|cte|pgvector)\\b/.test(text)) {
                            return 'Databases & SQL';
                        }
                        if (/\\b(algorithm|tree|graph|sort|search|stack|queue|heap|dp|dynamic programming|big o|trie|bfs|dfs|hash table|linked list|lru|bloom)\\b/.test(text)) {
                            return 'Algorithms & Data Structures';
                        }
                        if (/\\b(http|rest|graphql|cors|jwt|oauth|tls|https|dns|tcp|udp|xss|csrf|ssrf|security|encryption|hashing|websocket|dom|css|html|api)\\b/.test(text)) {
                            return 'Web, APIs & Security';
                        }
                        if (/\\b(docker|kubernetes|ci\\/cd|git|linux|os|thread|process|cloud|serverless|terraform|prometheus|devops|ssh|chmod|s3)\\b/.test(text)) {
                            return 'Cloud, DevOps, OS & Git';
                        }
                        return 'Java & Software Engineering';
                    }

                    function renderCategoryChart() {
                        const counts = {};
                        allDocs.forEach(d => {
                            const cat = classify(d);
                            counts[cat] = (counts[cat] || 0) + 1;
                        });
                        const palette = {
                            'Java & Software Engineering': '#38bdf8',
                            'Web, APIs & Security': '#818cf8',
                            'AI, ML & Search': '#22c55e',
                            'Cloud, DevOps, OS & Git': '#f59e0b',
                            'Algorithms & Data Structures': '#c084fc',
                            'Databases & SQL': '#fb7185'
                        };
                        const entries = Object.entries(counts).sort((a, b) => b[1] - a[1]);
                        const max = entries.length ? entries[0][1] : 1;
                        categoryChart.innerHTML = entries.map(([cat, count]) => {
                            const pctOfTotal = allDocs.length ? Math.round((count / allDocs.length) * 100) : 0;
                            const barWidth = Math.round((count / max) * 100);
                            const color = palette[cat] || '#38bdf8';
                            return '<div class="bar-row">'
                                + '<div class="bar-head"><span>' + esc(cat) + '</span><span><strong>' + count + '</strong> (' + pctOfTotal + '%)</span></div>'
                                + '<div class="bar-track"><div class="bar-value" style="width:' + barWidth + '%; background:' + color + ';"></div></div>'
                                + '</div>';
                        }).join('');
                    }

                    function renderDocs(filterText) {
                        const q = (filterText || '').toLowerCase();
                        const filtered = allDocs.filter(d =>
                            (d.id + ' ' + d.title + ' ' + d.content + ' ' + d.answer).toLowerCase().includes(q)
                        );
                        kpiTotal.textContent = allDocs.length;
                        docCount.textContent = allDocs.length;
                        const visible = (showAll || q.length > 0) ? filtered : filtered.slice(0, 60);
                        docsSummary.textContent = q.length > 0
                            ? ('Found ' + filtered.length + ' matching cards out of ' + allDocs.length + '.')
                            : ('Showing ' + visible.length + ' of ' + allDocs.length + ' cards.');
                        toggleAllBtn.style.display = q.length > 0 || allDocs.length <= 60 ? 'none' : 'inline-block';
                        toggleAllBtn.textContent = showAll ? 'Show First 60' : ('Show All ' + allDocs.length);

                        docsList.innerHTML = visible.map(d =>
                            '<div class="step-box">'
                            + '<div class="step-num">' + esc(d.id) + '</div>'
                            + '<h3 style="margin-top:4px;">' + esc(d.title) + '</h3>'
                            + '<p style="font-size:0.84rem; color:var(--accent); margin:0 0 8px;">Keywords: ' + esc(d.content) + '</p>'
                            + '<p style="font-size:0.89rem; color:var(--muted); margin:0;">' + esc(d.answer) + '</p>'
                            + '</div>'
                        ).join('');
                    }

                    toggleAllBtn.addEventListener('click', () => {
                        showAll = !showAll;
                        renderDocs(filterInput.value);
                    });

                    async function loadDocs() {
                        const res = await fetch('/api/documents');
                        allDocs = await res.json();
                        const idInput = document.getElementById('doc-id');
                        if (idInput && !idInput.value) {
                            idInput.value = 'DOC-' + String(allDocs.length + 1).padStart(3, '0');
                        }
                        renderCategoryChart();
                        renderDocs(filterInput.value);
                    }

                    filterInput.addEventListener('input', () => renderDocs(filterInput.value));

                    addForm.addEventListener('submit', async e => {
                        e.preventDefault();
                        const payload = {
                            id: document.getElementById('doc-id').value.trim(),
                            title: document.getElementById('doc-title').value.trim(),
                            content: document.getElementById('doc-content').value.trim(),
                            answer: document.getElementById('doc-answer').value.trim()
                        };
                        const res = await fetch('/api/documents', {
                            method: 'POST',
                            headers: { 'Content-Type': 'application/json' },
                            body: JSON.stringify(payload)
                        });
                        const data = await res.json();
                        if (!res.ok) {
                            addStatus.style.color = 'var(--red)';
                            addStatus.textContent = data.error || 'Could not add document.';
                            return;
                        }
                        addStatus.style.color = 'var(--green)';
                        addStatus.textContent = 'Added ' + payload.id + '!';
                        addForm.reset();
                        await loadDocs();
                    });

                    loadDocs();
                })();
                </script>
                """;
        return WebLayout.render("/knowledge-base", "Knowledge Base", body);
    }
}
