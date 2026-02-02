package com.librarian.raw.fixer.config;

import cn.hutool.core.io.resource.ClassPathResource;
import com.librarian.common.config.GlobalConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public class RawLLMConfigProperty {

    private static final Logger log = LoggerFactory.getLogger(RawLLMConfigProperty.class);

    private String llmAccessToken;

    private String fixSpaceDirPath;

    private String libraryDatabasePath;

    private Integer maxRetryCount;

    public RawLLMConfigProperty() {
        InputStream configInputStream = new ClassPathResource(GlobalConfig.CONFIGURATION_FILE_NAME).getStream();
        Properties properties = new Properties();
        try {
            properties.load(configInputStream);
            llmAccessToken = (String) properties.get("config.llm.api-key");
            fixSpaceDirPath = (String) properties.get("config.fix-space-dir");
            libraryDatabasePath = (String) properties.get("config.library-database-path");
        } catch (IOException e) {
            log.error("ConfigPropertyInitError: ", e);
        }
    }

    public void setLLMAccessToken(String llmAccessToken) {
        this.llmAccessToken = llmAccessToken;
    }

    public void setFixSpaceDirPath(String fixSpaceDirPath) {
        this.fixSpaceDirPath = fixSpaceDirPath;
    }

    public void setLibraryDatabasePath(String libraryDatabasePath) {
        this.libraryDatabasePath = libraryDatabasePath;
    }

    public void setMaxRetryCount(Integer maxRetryCount) {
        this.maxRetryCount = maxRetryCount;
    }

    public String getLLMAccessToken() {
        return llmAccessToken;
    }

    public String getFixSpaceDirPath() {
        return fixSpaceDirPath;
    }

    public String getLibraryDatabasePath() {
        return libraryDatabasePath;
    }

    public Integer getMaxRetryCount() {
        return maxRetryCount;
    }
}
