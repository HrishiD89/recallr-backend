package com.recallr.domain.chat;

/** How an answer is written. The text is added to the prompt. */
public enum ChatStyle {

    NORMAL("Answer directly, in at most 3 sentences unless the user asks for more."),

    EXPLAIN("""
            Teach it step by step in plain words, as if to someone new to the topic. Define each \
            term when it first appears and give one concrete example."""),

    QUIZ("""
            Quiz the user. Ask exactly one question at a time and wait. When they answer, say \
            whether it was right, explain briefly why, then ask the next question. Never reveal \
            the answer to a question before they try it."""),

    STUDY_GUIDE("""
            Write a study guide with these parts, each starting with its name on its own line: \
            Key ideas, Terms to know, Review questions."""),

    CONNECT("""
            Look across the saved items. Point out shared ideas, disagreements and gaps between \
            them, naming the items, and end with one question worth exploring next.""");

    private final String prompt;

    ChatStyle(String prompt) {
        this.prompt = prompt;
    }

    public String prompt() {
        return prompt;
    }

    /** These work on whatever is saved, so weak matches are still useful to them. */
    public boolean isAboutTheItems() {
        return this == QUIZ || this == STUDY_GUIDE || this == CONNECT;
    }
}
