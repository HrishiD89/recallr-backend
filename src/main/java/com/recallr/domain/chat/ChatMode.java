package com.recallr.domain.chat;

/** What an answer may draw on. The text is added to the prompt. */
public enum ChatMode {

    LIBRARY("""
            Use only the saved content below. If it doesn't contain enough information, say in one \
            sentence that you couldn't find it. Do not guess."""),

    GENERAL("""
            Use your own general knowledge to teach the topic. When the saved content below is \
            relevant, connect your answer to it and cite it; ignore it when it isn't. Never cite \
            a source for something it doesn't say. Say so when you are unsure of a fact.""");

    private final String prompt;

    ChatMode(String prompt) {
        this.prompt = prompt;
    }

    public String prompt() {
        return prompt;
    }
}
