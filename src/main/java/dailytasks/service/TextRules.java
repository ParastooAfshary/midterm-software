package dailytasks.service;

final class TextRules {
    private TextRules() {}
    static String clean(String value) { return value == null ? "" : value.strip(); }
    static int length(String value) { return value.codePointCount(0, value.length()); }
}
