package com.librarian.cli.starter.config;

import cn.hutool.core.io.resource.ClassPathResource;
import com.librarian.common.config.GlobalConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public class ConfigProperty {

    private static final Logger log = LoggerFactory.getLogger(ConfigProperty.class);

    private String llmAccessToken;

    private String fixSpaceDirPath;

    private String libraryDatabasePath;

    private Integer maxRetryCount;

    private Boolean includeUsageChange;

    private Boolean includeJavadoc;

    private Boolean includeSignatureChange;

    private Boolean includeSlicing;

    private Boolean includeRefine;

    public ConfigProperty() {
        InputStream configInputStream = new ClassPathResource(GlobalConfig.CONFIGURATION_FILE_NAME).getStream();
        Properties properties = new Properties();
        try {
            properties.load(configInputStream);
            llmAccessToken = (String) properties.get("config.llm.api-key");
            fixSpaceDirPath = (String) properties.get("config.fix-space-dir");
            libraryDatabasePath = (String) properties.get("config.library-database-path");
            maxRetryCount = Integer.parseInt((String) properties.get("config.llm.max-retry-count"));
            // fix hint configuration
            includeUsageChange = Boolean.parseBoolean((String) properties.get("config.include-usage-change"));
            includeJavadoc = Boolean.parseBoolean((String) properties.get("config.include-javadoc"));
            includeSignatureChange = Boolean.parseBoolean((String) properties.get("config.include-signature-change"));
            // enable module configuration
            includeSlicing = Boolean.parseBoolean((String) properties.get("config.include-slicing"));
            includeRefine = Boolean.parseBoolean((String) properties.get("config.include-refine"));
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

    public Boolean getIncludeJavadoc() {
        return includeJavadoc;
    }

    public void setIncludeJavadoc(Boolean includeJavadoc) {
        this.includeJavadoc = includeJavadoc;
    }

    public Boolean getIncludeSignatureChange() {
        return includeSignatureChange;
    }

    public Boolean getIncludeSlicing() {
        return includeSlicing;
    }

    public void setIncludeSignatureChange(Boolean includeSignatureChange) {
        this.includeSignatureChange = includeSignatureChange;
    }

    public Boolean getIncludeUsageChange() {
        return includeUsageChange;
    }

    public void setIncludeUsageChange(Boolean includeUsageChange) {
        this.includeUsageChange = includeUsageChange;
    }

    public void setLlmAccessToken(String llmAccessToken) {
        this.llmAccessToken = llmAccessToken;
    }

    public void setIncludeSlicing(Boolean includeSlicing) {
        this.includeSlicing = includeSlicing;
    }

    public Boolean getIncludeRefine() {
        return includeRefine;
    }

    public void setIncludeRefine(Boolean includeRefine) {
        this.includeRefine = includeRefine;
    }
}
