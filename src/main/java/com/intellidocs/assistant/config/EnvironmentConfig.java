package com.intellidocs.assistant.config;

import io.github.cdimascio.dotenv.Dotenv;
import io.github.cdimascio.dotenv.DotenvException;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Configuration class to automatically load environment variables from .env file
 * This eliminates the need to manually export GEMINI_API_KEY before starting the application
 */
@Component
public class EnvironmentConfig {
    
    private static final Logger logger = LoggerFactory.getLogger(EnvironmentConfig.class);
    
    @PostConstruct
    public void loadEnvironmentVariables() {
        try {
            // Load .env file from the root directory
            Dotenv dotenv = Dotenv.configure()
                    .ignoreIfMalformed()
                    .ignoreIfMissing()
                    .load();
            
            // Set environment variables for the current process
            dotenv.entries().forEach(entry -> {
                String key = entry.getKey();
                String value = entry.getValue();
                
                // Only set if not already present in system environment
                if (System.getenv(key) == null && System.getProperty(key) == null) {
                    System.setProperty(key, value);
                    logger.info("Loaded environment variable: {}", key);
                }
            });
            
            // Verify Gemini API key is available
            String geminiApiKey = System.getProperty("GEMINI_API_KEY");
            if (geminiApiKey == null) {
                geminiApiKey = System.getenv("GEMINI_API_KEY");
            }
            
            if (geminiApiKey != null && !geminiApiKey.trim().isEmpty()) {
                logger.info("✅ Gemini API key successfully loaded");
            } else {
                logger.warn("⚠️  Gemini API key not found. Please ensure GEMINI_API_KEY is set in .env file");
            }
            
        } catch (DotenvException e) {
            logger.warn("Could not load .env file: {}. Using system environment variables only.", e.getMessage());
        } catch (Exception e) {
            logger.error("Error loading environment configuration: {}", e.getMessage(), e);
        }
    }
}
