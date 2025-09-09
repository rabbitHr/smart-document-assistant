package com.intellidocs.assistant;

import dev.langchain4j.data.document.loader.FileSystemDocumentLoader;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.EmbeddingStoreIngestor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class DocumentService {
    
    private static final Logger log = LoggerFactory.getLogger(DocumentService.class);
    
    @Value("${ai.docs.location}")
    private String docsLocation;
    
    private final EmbeddingStore<TextSegment> embeddingStore;
    
    public DocumentService(EmbeddingStore<TextSegment> embeddingStore) {
        this.embeddingStore = embeddingStore;
    }
    
    /**
     * Reindex all documents in the docs directory
     * This can be called when new documents are uploaded
     */
    public void reindexDocuments() {
        try {
            if (docsLocation == null || docsLocation.isEmpty()) {
                log.warn("No document location specified");
                return;
            }
            
            Path docsPath = Paths.get(docsLocation);
            if (!Files.exists(docsPath)) {
                log.warn("Documents directory does not exist: {}", docsLocation);
                return;
            }
            
            log.info("Reindexing documents from {}", docsLocation);
            
            // Clear existing embeddings
            // Note: InMemoryEmbeddingStore doesn't have a clear method, 
            // so we'll just add new documents (they'll be duplicated until restart)
            
            // Load and index new documents
            var docs = FileSystemDocumentLoader.loadDocuments(docsLocation);
            if (!docs.isEmpty()) {
                EmbeddingStoreIngestor.ingest(docs, embeddingStore);
                log.info("Successfully reindexed {} documents", docs.size());
            } else {
                log.info("No documents found to index");
            }
            
        } catch (Exception e) {
            log.error("Error reindexing documents", e);
            throw new RuntimeException("Failed to reindex documents: " + e.getMessage());
        }
    }
    
    /**
     * Get list of uploaded documents
     */
    public List<String> getUploadedDocuments() {
        try {
            Path docsPath = Paths.get(docsLocation);
            if (!Files.exists(docsPath)) {
                return List.of();
            }
            
            return Files.list(docsPath)
                    .filter(Files::isRegularFile)
                    .map(path -> path.getFileName().toString())
                    .collect(Collectors.toList());
                    
        } catch (IOException e) {
            log.error("Error listing documents", e);
            return List.of();
        }
    }
    
    /**
     * Check if documents directory exists and create if needed
     */
    public void ensureDocsDirectoryExists() {
        try {
            Path docsPath = Paths.get(docsLocation);
            if (!Files.exists(docsPath)) {
                Files.createDirectories(docsPath);
                log.info("Created documents directory: {}", docsLocation);
            }
        } catch (IOException e) {
            log.error("Failed to create documents directory", e);
        }
    }
    
    /**
     * Get the docs location path
     */
    public String getDocsLocation() {
        return docsLocation;
    }
}
