package com.recallr.infrastructure.ai;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AiPropertiesTest {

    @Test
    void refusesToStartWithoutAKey() {
        AiProperties props = new AiProperties();
        AiProperties.ChatModel model = new AiProperties.ChatModel();
        model.setKey("m");
        props.setChatModels(List.of(model));
        props.setLibraryModel("m");
        props.setGeneralModel("m");

        for (String missing : new String[]{null, "", "${OPENROUTER_API_KEY}"}) {
            props.setApiKey(missing);
            assertThrows(IllegalStateException.class, props::validate);
        }
        props.setApiKey("key");
        props.validate();
    }
}
