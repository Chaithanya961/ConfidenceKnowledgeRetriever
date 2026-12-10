package web;

/**
 * Facade routing page requests to the specialized page renderers.
 */
public final class WebPages {

    private WebPages() {
    }

    public static String homePage(boolean semanticAvailable) {
        return WebHomePage.render(semanticAvailable);
    }

    public static String howItWorksPage() {
        return WebGuidePages.howItWorksPage();
    }

    public static String scoringPage() {
        return WebGuidePages.scoringPage();
    }

    public static String knowledgeBasePage() {
        return WebGuidePages.knowledgeBasePage();
    }
}
