package web;

/**
 * Renders the primary interactive Q&amp;A page (/) with SVG confidence gauge and ranked bar chart.
 */
public final class WebHomePage {

    private WebHomePage() {
    }

    public static String render(boolean semanticAvailable) {
        String defaultMode = semanticAvailable ? "semantic" : "jaccard";
        String body = """
                <h1>Ask &amp; Visualize Confidence</h1>
                <p class="lead">
                    Ask any question across <strong>500+ knowledge cards</strong>. Watch the live confidence gauge,
                    compare top candidate scores against the <code>40%</code> and <code>75%</code> safety gates, and see how Gemini AI responds.
                </p>

                <div class="card">
                    <form id="ask-form" style="display:flex; gap:10px; flex-wrap:wrap;">
                        <input id="question-input" type="text" style="flex:1 1 340px;"
                               placeholder="e.g. How does Java clean up unused RAM?" autocomplete="off">
                        <button type="submit">Analyze &amp; Answer</button>
                    </form>

                    <div class="grid-2" style="margin-top:14px; gap:12px;">
                        <div class="step-box" style="padding:11px 14px;">
                            <div class="step-num" style="margin-bottom:6px;">Search Engine</div>
                            <label style="margin-right:16px; font-size:0.9rem; cursor:pointer;">
                                <input type="radio" name="retriever-mode" value="semantic" {{SEMANTIC_CHECKED}} {{SEMANTIC_DISABLED}}> Semantic AI (Embeddings)
                            </label>
                            <label style="font-size:0.9rem; cursor:pointer;">
                                <input type="radio" name="retriever-mode" value="jaccard" {{JACCARD_CHECKED}}> Exact-Word (Jaccard)
                            </label>
                        </div>
                        <div class="step-box" style="padding:11px 14px;">
                            <div class="step-num" style="margin-bottom:6px;">Guardrail Below 40%</div>
                            <label style="margin-right:16px; font-size:0.9rem; cursor:pointer;">
                                <input type="radio" name="fallback-mode" value="false" checked> Strict RAG (Block AI)
                            </label>
                            <label style="font-size:0.9rem; cursor:pointer;">
                                <input type="radio" name="fallback-mode" value="true"> General Gemini Fallback
                            </label>
                        </div>
                    </div>

                    <div class="chip-row">
                        <span style="color:var(--muted); font-size:0.84rem; align-self:center;">Try examples:</span>
                        <button type="button" class="chip" data-q="What is JVM in Java?">Exact match (&ge; 75%)</button>
                        <button type="button" class="chip" data-q="How does Java clean up unused RAM?">Paraphrase (Semantic shines)</button>
                        <button type="button" class="chip" data-q="polymorphism in java">Partial match (40%–74%)</button>
                        <button type="button" class="chip" data-q="What is the cafeteria lunch menu today?">Unrelated (&lt; 40%)</button>
                        <button type="button" class="chip" data-q="   ">Blank input (Error)</button>
                    </div>
                </div>

                <div id="dashboard" style="display:none;">
                    <div class="grid-hero">
                        <div class="card" style="display:flex; flex-direction:column; align-items:center; justify-content:center; text-align:center;">
                            <div class="step-num" style="margin-bottom:8px;">Confidence Meter</div>
                            <svg id="gauge-svg" viewBox="0 0 240 145" style="width:100%; max-width:250px; overflow:visible;">
                                <!-- Background zone arcs (0-40% red, 40-75% amber, 75-100% green) -->
                                <path d="M 25 120 A 95 95 0 0 1 90.6 29.7" fill="none" stroke="rgba(244,63,94,0.28)" stroke-width="16" stroke-linecap="round"/>
                                <path d="M 90.6 29.7 A 95 95 0 0 1 187.2 52.8" fill="none" stroke="rgba(245,158,11,0.28)" stroke-width="16"/>
                                <path d="M 187.2 52.8 A 95 95 0 0 1 215 120" fill="none" stroke="rgba(34,197,94,0.28)" stroke-width="16" stroke-linecap="round"/>

                                <!-- Active progress arc -->
                                <path id="gauge-arc" d="M 25 120 A 95 95 0 0 1 215 120" fill="none" stroke="#38bdf8" stroke-width="16"
                                      stroke-linecap="round" stroke-dasharray="298.45" stroke-dashoffset="298.45"
                                      style="transition: stroke-dashoffset 0.55s cubic-bezier(0.22,1,0.36,1), stroke 0.3s;"/>

                                <!-- Threshold labels -->
                                <text x="16" y="138" fill="#94a3b8" font-size="10">0%</text>
                                <text x="80" y="17" fill="#f59e0b" font-size="10" font-weight="700">40%</text>
                                <text x="190" y="42" fill="#22c55e" font-size="10" font-weight="700">75%</text>
                                <text x="205" y="138" fill="#94a3b8" font-size="10">100%</text>

                                <!-- Needle -->
                                <g id="gauge-needle" transform="rotate(-90 120 120)" style="transition: transform 0.55s cubic-bezier(0.22,1,0.36,1);">
                                    <line x1="120" y1="120" x2="120" y2="42" stroke="#f8fafc" stroke-width="3" stroke-linecap="round"/>
                                    <circle cx="120" cy="120" r="6" fill="#38bdf8"/>
                                </g>

                                <text id="gauge-pct" x="120" y="102" text-anchor="middle" fill="#f8fafc" font-size="28" font-weight="800">0%</text>
                                <text id="gauge-raw" x="120" y="140" text-anchor="middle" fill="#94a3b8" font-size="11">Score: 0.00</text>
                            </svg>
                            <span id="tier-badge" class="badge" style="margin-top:8px;"></span>
                        </div>

                        <div style="display:flex; flex-direction:column; gap:18px;">
                            <div class="card" style="margin-bottom:0;">
                                <div style="display:flex; justify-content:space-between; align-items:center; flex-wrap:wrap; gap:8px;">
                                    <h2 style="margin:0;">Deterministic Confidence Gate</h2>
                                    <span id="engine-pill" class="pill" style="margin:0;"></span>
                                </div>
                                <p id="decision-text" style="font-size:1.06rem; margin:12px 0 6px;"></p>
                                <p id="score-caption" style="color:var(--muted); font-size:0.86rem; margin:0;"></p>
                            </div>

                            <div id="ai-panel" class="card" style="margin-bottom:0;">
                                <div style="display:flex; justify-content:space-between; align-items:center; flex-wrap:wrap; gap:8px;">
                                    <h2 style="margin:0;">Gemini AI Grounded Response</h2>
                                    <span id="ai-badge" class="badge"></span>
                                </div>
                                <p id="ai-text" style="font-size:1.02rem; margin:12px 0 6px;"></p>
                                <p id="ai-caption" style="color:var(--muted); font-size:0.86rem; margin:0;"></p>
                            </div>
                        </div>
                    </div>

                    <div id="details-panel" class="grid-2" style="margin-top:18px;">
                        <div class="card" style="margin-bottom:0;">
                            <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:10px;">
                                <h3 style="margin:0;">Top Candidate Scores (Chart)</h3>
                                <span style="font-size:0.8rem; color:var(--muted);">Dashed lines = 40% &amp; 75%</span>
                            </div>
                            <div id="matches-chart" style="position:relative;"></div>
                        </div>

                        <div class="card" style="margin-bottom:0;">
                            <h3>Normalized Query Words</h3>
                            <p style="color:var(--muted); font-size:0.88rem; margin-top:0;">
                                How your question is cleaned before scoring (lowercased, punctuation removed, split into tokens):
                            </p>
                            <div id="tokens-box" style="margin-bottom:16px;"></div>
                            <div id="matches-table-wrap"></div>
                        </div>
                    </div>
                </div>

                <script>
                (function() {
                    const form = document.getElementById('ask-form');
                    const input = document.getElementById('question-input');
                    const dashboard = document.getElementById('dashboard');
                    const gaugeArc = document.getElementById('gauge-arc');
                    const gaugeNeedle = document.getElementById('gauge-needle');
                    const gaugePct = document.getElementById('gauge-pct');
                    const gaugeRaw = document.getElementById('gauge-raw');
                    const tierBadge = document.getElementById('tier-badge');
                    const enginePill = document.getElementById('engine-pill');
                    const decisionText = document.getElementById('decision-text');
                    const scoreCaption = document.getElementById('score-caption');
                    const aiPanel = document.getElementById('ai-panel');
                    const aiBadge = document.getElementById('ai-badge');
                    const aiText = document.getElementById('ai-text');
                    const aiCaption = document.getElementById('ai-caption');
                    const detailsPanel = document.getElementById('details-panel');
                    const matchesChart = document.getElementById('matches-chart');
                    const tokensBox = document.getElementById('tokens-box');
                    const matchesTableWrap = document.getElementById('matches-table-wrap');

                    const ARC_LEN = 298.45;

                    function updateGauge(score, color) {
                        const clamped = Math.max(0, Math.min(1, score));
                        const pct = Math.round(clamped * 100);
                        gaugeArc.style.strokeDashoffset = String(ARC_LEN * (1 - clamped));
                        gaugeArc.style.stroke = color;
                        gaugeNeedle.setAttribute('transform', 'rotate(' + (-90 + clamped * 180) + ' 120 120)');
                        gaugePct.textContent = pct + '%';
                        gaugeRaw.textContent = 'Score: ' + clamped.toFixed(2);
                    }

                    function esc(str) {
                        return String(str).replace(/[&<>"']/g, s => ({
                            '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
                        }[s]));
                    }

                    async function runQuery(question) {
                        const modeEl = document.querySelector('input[name="retriever-mode"]:checked');
                        const fallbackEl = document.querySelector('input[name="fallback-mode"]:checked');
                        const mode = modeEl ? modeEl.value : '{{DEFAULT_MODE}}';
                        const fallback = fallbackEl ? fallbackEl.value : 'false';

                        dashboard.style.display = 'block';
                        aiPanel.style.display = 'block';
                        aiBadge.className = 'badge badge-low';
                        aiBadge.textContent = 'Analyzing...';
                        aiText.textContent = 'Scoring across 500+ documents (' + mode + ')...';
                        aiCaption.textContent = '';

                        const res = await fetch('/api/ask', {
                            method: 'POST',
                            headers: { 'Content-Type': 'application/json' },
                            body: JSON.stringify({ question, mode, fallback })
                        });
                        const data = await res.json();

                        if (data.error) {
                            updateGauge(0, '#f43f5e');
                            tierBadge.className = 'badge badge-unknown';
                            tierBadge.textContent = data.errorType || 'Validation Error';
                            enginePill.textContent = 'Input Guard';
                            decisionText.textContent = data.error;
                            scoreCaption.textContent = 'Custom safety exception caught before searching.';
                            aiPanel.style.display = 'none';
                            detailsPanel.style.display = 'none';
                            return;
                        }

                        const pct = Math.round(data.score * 100);
                        let color = '#f43f5e';
                        if (data.tier === 'HIGH') {
                            color = '#22c55e';
                            tierBadge.className = 'badge badge-high';
                            tierBadge.textContent = 'High Confidence';
                        } else if (data.tier === 'LOW') {
                            color = '#f59e0b';
                            tierBadge.className = 'badge badge-low';
                            tierBadge.textContent = 'Low Confidence';
                        } else {
                            tierBadge.className = 'badge badge-unknown';
                            tierBadge.textContent = 'Below 40% Threshold';
                        }
                        updateGauge(data.score, color);

                        enginePill.textContent = data.retrieverMode === 'semantic' ? 'Semantic Embeddings' : 'Exact-Word Jaccard';
                        decisionText.textContent = data.decision;
                        scoreCaption.textContent = 'Thresholds: >= 0.75 Direct Answer | 0.40–0.74 Low Confidence | < 0.40 Unknown';

                        if (data.aiStatus === 'GENERATED') {
                            aiBadge.className = data.tier === 'HIGH' ? 'badge badge-high' : 'badge badge-low';
                            aiBadge.textContent = 'Grounded · ' + data.aiModel;
                            aiText.textContent = data.aiAnswer;
                            aiCaption.textContent = 'Gemini answered strictly using the retrieved knowledge base cards.';
                        } else if (data.aiStatus === 'GENERAL_FALLBACK') {
                            aiBadge.className = 'badge badge-low';
                            aiBadge.textContent = 'General AI Fallback · ' + data.aiModel;
                            aiText.textContent = data.aiAnswer;
                            aiCaption.textContent = 'No local document reached 40%, so General Fallback mode let Gemini answer from general knowledge.';
                        } else if (data.aiStatus === 'BLOCKED') {
                            aiBadge.className = 'badge badge-unknown';
                            aiBadge.textContent = 'Hallucination Guardrail';
                            aiText.textContent = data.aiAnswer;
                            aiCaption.textContent = 'Strict RAG blocked Gemini below 40% confidence. Switch to "General Gemini Fallback" above to answer out-of-scope questions.';
                        } else {
                            aiBadge.className = 'badge badge-low';
                            aiBadge.textContent = data.aiStatus || 'Fallback';
                            aiText.textContent = data.aiAnswer || 'Deterministic answer returned.';
                            aiCaption.textContent = 'Deterministic ResponseDecider remains active.';
                        }

                        detailsPanel.style.display = 'grid';
                        tokensBox.innerHTML = data.tokens.length
                            ? data.tokens.map(t => '<span class="pill">' + esc(t) + '</span>').join('')
                            : '<span style="color:var(--muted);">No words extracted</span>';

                        if (!data.results.length) {
                            matchesChart.innerHTML = '<p style="color:var(--muted); margin:0;">No documents matched above 0.00.</p>';
                            matchesTableWrap.innerHTML = '';
                        } else {
                            const topSix = data.results.slice(0, 6);
                            const barsHtml = topSix.map((r, idx) => {
                                const p = Math.round(r.score * 100);
                                const barColor = r.score >= 0.75 ? '#22c55e' : (r.score >= 0.40 ? '#f59e0b' : '#f43f5e');
                                return '<div class="bar-row">'
                                    + '<div class="bar-head"><span><strong>#' + (idx + 1) + '</strong> <code>' + esc(r.id) + '</code> ' + esc(r.title) + '</span>'
                                    + '<strong>' + p + '%</strong></div>'
                                    + '<div class="bar-track">'
                                    + '<div class="bar-value" style="width:' + p + '%; background:' + barColor + ';"></div>'
                                    + '<div style="position:absolute; left:40%; top:-3px; bottom:-3px; width:1px; border-left:1px dashed #f59e0b;"></div>'
                                    + '<div style="position:absolute; left:75%; top:-3px; bottom:-3px; width:1px; border-left:1px dashed #22c55e;"></div>'
                                    + '</div></div>';
                            }).join('');
                            matchesChart.innerHTML = barsHtml;

                            const rows = data.results.slice(0, 5).map((r, i) =>
                                '<tr><td>#' + (i + 1) + '</td><td><code>' + esc(r.id) + '</code> ' + esc(r.title)
                                + '</td><td><strong>' + r.score.toFixed(2) + '</strong></td></tr>'
                            ).join('');
                            matchesTableWrap.innerHTML = '<table><thead><tr><th>Rank</th><th>Top Card</th><th>Score</th></tr></thead><tbody>'
                                + rows + '</tbody></table>';
                        }
                    }

                    form.addEventListener('submit', e => {
                        e.preventDefault();
                        runQuery(input.value);
                    });

                    document.querySelectorAll('.chip').forEach(btn => {
                        btn.addEventListener('click', () => {
                            input.value = btn.getAttribute('data-q');
                            runQuery(input.value);
                        });
                    });
                })();
                </script>
                """.replace("{{SEMANTIC_CHECKED}}", semanticAvailable ? "checked" : "")
                   .replace("{{SEMANTIC_DISABLED}}", semanticAvailable ? "" : "disabled")
                   .replace("{{JACCARD_CHECKED}}", semanticAvailable ? "" : "checked")
                   .replace("{{DEFAULT_MODE}}", defaultMode);
        return WebLayout.render("/", "Ask & Visualize", body);
    }
}
