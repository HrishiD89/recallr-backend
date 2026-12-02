package com.recallr.domain.content.extraction;

public interface TextExtractor {

    String extract(String url) throws Exception;

    String name();
}