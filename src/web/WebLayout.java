package web;

/**
 * Provides the shared HTML shell, navigation bar, and modern glassmorphic dark styling across all web pages.
 */
public final class WebLayout {

    private WebLayout() {
    }

    /**
     * Wraps page-specific content in the shared navigation and responsive styling shell.
     */
    public static String render(String activeRoute, String title, String bodyHtml) {
        return """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1.0">
                    <title>{{TITLE}} — Confidence Knowledge Retriever</title>
                    <style>
                        :root {
                            --bg: #070b14;
                            --bg-grad-1: rgba(56, 189, 248, 0.14);
                            --bg-grad-2: rgba(139, 92, 246, 0.14);
                            --surface: rgba(17, 25, 40, 0.86);
                            --surface-solid: #111928;
                            --surface-alt: rgba(15, 23, 42, 0.78);
                            --border: rgba(148, 163, 184, 0.18);
                            --border-strong: rgba(56, 189, 248, 0.35);
                            --text: #f8fafc;
                            --muted: #94a3b8;
                            --accent: #38bdf8;
                            --accent-2: #818cf8;
                            --accent-hover: #0ea5e9;
                            --green: #22c55e;
                            --green-bg: rgba(34, 197, 94, 0.15);
                            --amber: #f59e0b;
                            --amber-bg: rgba(245, 158, 11, 0.15);
                            --red: #f43f5e;
                            --red-bg: rgba(244, 63, 94, 0.15);
                            --shadow: 0 18px 40px -18px rgba(0, 0, 0, 0.7);
                        }
                        * { box-sizing: border-box; }
                        body {
                            margin: 0;
                            font-family: "Inter", -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
                            background:
                                radial-gradient(circle at 12% 8%, var(--bg-grad-1), transparent 36%),
                                radial-gradient(circle at 88% 12%, var(--bg-grad-2), transparent 38%),
                                var(--bg);
                            color: var(--text);
                            line-height: 1.6;
                            min-height: 100vh;
                            font-variant-numeric: tabular-nums;
                        }
                        header {
                            background: rgba(7, 11, 20, 0.82);
                            backdrop-filter: blur(14px);
                            border-bottom: 1px solid var(--border);
                            position: sticky;
                            top: 0;
                            z-index: 30;
                        }
                        .nav-wrap {
                            max-width: 1120px;
                            margin: 0 auto;
                            padding: 14px 22px;
                            display: flex;
                            flex-wrap: wrap;
                            align-items: center;
                            justify-content: space-between;
                            gap: 14px;
                        }
                        .brand {
                            font-weight: 700;
                            font-size: 1.06rem;
                            color: var(--text);
                            text-decoration: none;
                            display: flex;
                            align-items: center;
                            gap: 10px;
                            letter-spacing: -0.01em;
                        }
                        .brand-dot {
                            width: 11px;
                            height: 11px;
                            border-radius: 50%;
                            background: linear-gradient(135deg, var(--accent), var(--accent-2));
                            box-shadow: 0 0 14px rgba(56, 189, 248, 0.75);
                            display: inline-block;
                        }
                        nav {
                            display: flex;
                            flex-wrap: wrap;
                            gap: 6px;
                        }
                        nav a {
                            color: var(--muted);
                            text-decoration: none;
                            padding: 7px 14px;
                            border-radius: 10px;
                            font-size: 0.9rem;
                            font-weight: 500;
                            transition: all 0.18s ease;
                        }
                        nav a:hover {
                            background: rgba(56, 189, 248, 0.1);
                            color: var(--text);
                        }
                        nav a.active {
                            background: linear-gradient(135deg, var(--accent), var(--accent-2));
                            color: #061325;
                            font-weight: 700;
                            box-shadow: 0 6px 18px -6px rgba(56, 189, 248, 0.65);
                        }
                        main {
                            max-width: 1120px;
                            margin: 0 auto;
                            padding: 30px 22px 64px;
                        }
                        h1 {
                            margin: 0 0 8px;
                            font-size: 2rem;
                            letter-spacing: -0.02em;
                            background: linear-gradient(90deg, #ffffff, #bae6fd);
                            -webkit-background-clip: text;
                            -webkit-text-fill-color: transparent;
                        }
                        h2 { margin: 0 0 12px; font-size: 1.25rem; letter-spacing: -0.01em; }
                        h3 { margin: 0 0 8px; font-size: 1.02rem; }
                        p.lead { color: var(--muted); margin: 0 0 24px; font-size: 1.02rem; max-width: 78ch; }
                        .card {
                            background: var(--surface);
                            backdrop-filter: blur(12px);
                            border: 1px solid var(--border);
                            border-top-color: rgba(255, 255, 255, 0.14);
                            border-radius: 16px;
                            padding: 22px;
                            margin-bottom: 20px;
                            box-shadow: var(--shadow);
                        }
                        .grid-2 {
                            display: grid;
                            grid-template-columns: repeat(auto-fit, minmax(300px, 1fr));
                            gap: 18px;
                        }
                        .grid-3 {
                            display: grid;
                            grid-template-columns: repeat(auto-fit, minmax(230px, 1fr));
                            gap: 16px;
                        }
                        .grid-hero {
                            display: grid;
                            grid-template-columns: minmax(260px, 320px) 1fr;
                            gap: 18px;
                        }
                        @media (max-width: 760px) {
                            .grid-hero { grid-template-columns: 1fr; }
                        }
                        input[type="text"], input[type="range"], textarea {
                            width: 100%;
                            font-family: inherit;
                        }
                        input[type="text"], textarea {
                            padding: 13px 15px;
                            border-radius: 12px;
                            border: 1px solid var(--border);
                            background: rgba(7, 11, 20, 0.8);
                            color: var(--text);
                            font-size: 0.98rem;
                            transition: border-color 0.15s, box-shadow 0.15s;
                        }
                        input[type="text"]:focus, textarea:focus {
                            outline: none;
                            border-color: var(--accent);
                            box-shadow: 0 0 0 3px rgba(56, 189, 248, 0.18);
                        }
                        button, .btn {
                            background: linear-gradient(135deg, var(--accent), var(--accent-2));
                            color: #061325;
                            border: none;
                            border-radius: 12px;
                            padding: 12px 20px;
                            font-size: 0.95rem;
                            font-weight: 700;
                            cursor: pointer;
                            text-decoration: none;
                            display: inline-flex;
                            align-items: center;
                            justify-content: center;
                            gap: 6px;
                            transition: transform 0.12s ease, filter 0.15s ease;
                        }
                        button:hover, .btn:hover { filter: brightness(1.08); transform: translateY(-1px); }
                        button:active { transform: translateY(0); }
                        .chip-row {
                            display: flex;
                            flex-wrap: wrap;
                            gap: 8px;
                            margin-top: 14px;
                        }
                        .chip {
                            background: rgba(15, 23, 42, 0.9);
                            color: var(--text);
                            border: 1px solid var(--border);
                            border-radius: 999px;
                            padding: 6px 13px;
                            font-size: 0.84rem;
                            font-weight: 500;
                            cursor: pointer;
                            transition: border-color 0.15s, color 0.15s, background 0.15s;
                        }
                        .chip:hover {
                            border-color: var(--accent);
                            color: var(--accent);
                            background: rgba(56, 189, 248, 0.08);
                            transform: none;
                            filter: none;
                        }
                        .badge {
                            display: inline-flex;
                            align-items: center;
                            gap: 6px;
                            padding: 5px 11px;
                            border-radius: 999px;
                            font-size: 0.8rem;
                            font-weight: 700;
                            letter-spacing: 0.01em;
                        }
                        .badge-high { background: var(--green-bg); color: var(--green); border: 1px solid rgba(34,197,94,0.38); }
                        .badge-low { background: var(--amber-bg); color: var(--amber); border: 1px solid rgba(245,158,11,0.38); }
                        .badge-unknown { background: var(--red-bg); color: var(--red); border: 1px solid rgba(244,63,94,0.38); }
                        .meter-track {
                            position: relative;
                            height: 14px;
                            background: rgba(7, 11, 20, 0.85);
                            border: 1px solid var(--border);
                            border-radius: 999px;
                            overflow: visible;
                            margin: 14px 0 24px;
                        }
                        .meter-fill {
                            height: 100%;
                            border-radius: 999px;
                            transition: width 0.45s cubic-bezier(0.22, 1, 0.36, 1);
                        }
                        .tick {
                            position: absolute;
                            top: -5px;
                            bottom: -5px;
                            width: 2px;
                            background: #e2e8f0;
                            opacity: 0.75;
                        }
                        .tick-label {
                            position: absolute;
                            top: 18px;
                            transform: translateX(-50%);
                            font-size: 0.75rem;
                            color: var(--muted);
                        }
                        .pill {
                            display: inline-block;
                            background: rgba(56, 189, 248, 0.13);
                            color: #7dd3fc;
                            border: 1px solid rgba(56, 189, 248, 0.28);
                            padding: 3px 10px;
                            border-radius: 7px;
                            font-size: 0.84rem;
                            margin: 3px 5px 3px 0;
                            font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
                        }
                        .pill-match {
                            background: rgba(34, 197, 94, 0.18);
                            color: #86efac;
                            border-color: rgba(34, 197, 94, 0.45);
                        }
                        table {
                            width: 100%;
                            border-collapse: collapse;
                            margin-top: 8px;
                        }
                        th, td {
                            text-align: left;
                            padding: 10px 12px;
                            border-bottom: 1px solid var(--border);
                            font-size: 0.91rem;
                        }
                        th { color: var(--muted); font-weight: 600; font-size: 0.82rem; text-transform: uppercase; letter-spacing: 0.04em; }
                        .step-box {
                            background: var(--surface-alt);
                            border: 1px solid var(--border);
                            border-radius: 12px;
                            padding: 15px;
                            transition: border-color 0.15s;
                        }
                        .step-box:hover { border-color: rgba(148, 163, 184, 0.34); }
                        .step-num {
                            color: var(--accent);
                            font-weight: 700;
                            font-size: 0.78rem;
                            text-transform: uppercase;
                            letter-spacing: 0.05em;
                        }
                        .bar-row {
                            margin-bottom: 11px;
                        }
                        .bar-head {
                            display: flex;
                            justify-content: space-between;
                            gap: 10px;
                            font-size: 0.88rem;
                            margin-bottom: 4px;
                        }
                        .bar-track {
                            position: relative;
                            height: 11px;
                            background: rgba(7, 11, 20, 0.9);
                            border: 1px solid var(--border);
                            border-radius: 999px;
                            overflow: visible;
                        }
                        .bar-value {
                            height: 100%;
                            border-radius: 999px;
                            transition: width 0.4s ease;
                        }
                        .kpi-grid {
                            display: grid;
                            grid-template-columns: repeat(auto-fit, minmax(170px, 1fr));
                            gap: 14px;
                            margin-bottom: 20px;
                        }
                        .kpi {
                            background: var(--surface);
                            border: 1px solid var(--border);
                            border-radius: 14px;
                            padding: 16px 18px;
                        }
                        .kpi-label { font-size: 0.78rem; color: var(--muted); text-transform: uppercase; letter-spacing: 0.05em; }
                        .kpi-num { font-size: 1.65rem; font-weight: 800; margin-top: 4px; color: var(--text); }
                        code {
                            background: rgba(7, 11, 20, 0.85);
                            padding: 2px 7px;
                            border-radius: 6px;
                            font-size: 0.88em;
                            color: #7dd3fc;
                            border: 1px solid rgba(56, 189, 248, 0.16);
                        }
                        footer {
                            text-align: center;
                            color: var(--muted);
                            font-size: 0.84rem;
                            padding: 22px;
                            border-top: 1px solid var(--border);
                        }
                    </style>
                </head>
                <body>
                    <header>
                        <div class="nav-wrap">
                            <a class="brand" href="/">
                                <span class="brand-dot"></span>
                                Confidence Knowledge Retriever
                            </a>
                            <nav>
                                {{NAV_HOME}}
                                {{NAV_HOW}}
                                {{NAV_SCORING}}
                                {{NAV_KB}}
                            </nav>
                        </div>
                    </header>
                    <main>
                        {{BODY}}
                    </main>
                    <footer>
                        Java 21 · Confidence-Gated RAG · Semantic Embeddings (500+ Docs) &amp; Jaccard Similarity
                    </footer>
                </body>
                </html>
                """
                .replace("{{TITLE}}", escapeHtml(title))
                .replace("{{NAV_HOME}}", navLink("/", "Ask &amp; Visualize", activeRoute))
                .replace("{{NAV_HOW}}", navLink("/how-it-works", "How It Works", activeRoute))
                .replace("{{NAV_SCORING}}", navLink("/scoring", "Scoring &amp; Math", activeRoute))
                .replace("{{NAV_KB}}", navLink("/knowledge-base", "Knowledge Base", activeRoute))
                .replace("{{BODY}}", bodyHtml);
    }

    private static String navLink(String href, String label, String activeRoute) {
        String cls = href.equals(activeRoute) ? " class=\"active\"" : "";
        return "<a href=\"" + href + "\"" + cls + ">" + label + "</a>";
    }

    public static String escapeHtml(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
