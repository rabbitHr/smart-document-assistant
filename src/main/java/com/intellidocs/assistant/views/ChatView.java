package com.intellidocs.assistant.views;

import com.intellidocs.assistant.AiAssistant;
import com.intellidocs.assistant.DocumentService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.messages.MessageInput;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.Scroller;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.component.upload.receivers.MemoryBuffer;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.theme.lumo.LumoUtility;
import org.vaadin.firitin.components.messagelist.MarkdownMessage;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

@PageTitle("Chat")
@Route(value = "", layout = MainLayout.class)
public class ChatView extends VerticalLayout {

    private String chatId = UUID.randomUUID().toString();
    private MessageInput messageInput = new MessageInput();
    private VerticalLayout messageList = new VerticalLayout();
    private AiAssistant aiAssistant;
    private DocumentService documentService;
    
    public ChatView(AiAssistant aiAssistant, DocumentService documentService) {
        this.aiAssistant = aiAssistant;
        this.documentService = documentService;
        
        setPadding(false);
        setSpacing(false);
        
        initializeLayout();
        createUploadArea();
        createChatArea();
        
        focusMessageInput();
    }

    private void initializeLayout() {
        messageList.setSpacing(true);
        messageList.addClassNames(LumoUtility.Padding.Horizontal.SMALL, LumoUtility.Margin.Horizontal.AUTO,
                LumoUtility.MaxWidth.SCREEN_MEDIUM);
    }

    private void createUploadArea() {
        // Upload section
        var uploadSection = new VerticalLayout();
        uploadSection.addClassNames(LumoUtility.Padding.MEDIUM, LumoUtility.Margin.Horizontal.AUTO,
                LumoUtility.MaxWidth.SCREEN_MEDIUM);
        
        var uploadHeader = new H3("📄 Upload Documents");
        uploadHeader.addClassNames(LumoUtility.Margin.Bottom.SMALL);
        
        var uploadDescription = new Paragraph("Upload PDF, DOC, TXT, or MD files to chat with your documents");
        uploadDescription.addClassNames(LumoUtility.TextColor.SECONDARY, LumoUtility.Margin.Bottom.MEDIUM);
        
        // File upload component
        var buffer = new MemoryBuffer();
        var upload = new Upload(buffer);
        upload.setAcceptedFileTypes(".pdf", ".doc", ".docx", ".txt", ".md", ".html");
        upload.setMaxFiles(1);
        upload.setMaxFileSize(10 * 1024 * 1024); // 10MB limit
        upload.setDropLabel(new Paragraph("Drop files here or click to upload"));
        
        // Upload success handler
        upload.addSucceededListener(event -> {
            try {
                String fileName = event.getFileName();
                InputStream fileData = buffer.getInputStream();
                
                // Ensure docs directory exists
                documentService.ensureDocsDirectoryExists();
                
                // Save uploaded file
                Path docsPath = Paths.get(documentService.getDocsLocation());
                Path filePath = docsPath.resolve(fileName);
                Files.copy(fileData, filePath, StandardCopyOption.REPLACE_EXISTING);
                
                // Try to reindex documents immediately
                try {
                    documentService.reindexDocuments();
                    
                    // Show success notification
                    var notification = Notification.show("✅ File uploaded and indexed successfully: " + fileName + 
                        ". You can now ask questions about it!", 5000, Notification.Position.TOP_CENTER);
                    notification.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
                    
                    // Add a message to chat
                    var uploadMessage = new MarkdownMessage("📁 **Document uploaded and indexed**: " + fileName + 
                        "\n\n*You can now ask questions about this document!*", 
                        "System");
                    uploadMessage.addClassName("system-message");
                    messageList.add(uploadMessage);
                    
                } catch (Exception e) {
                    // Fallback if reindexing fails
                    var notification = Notification.show("⚠️ File uploaded but indexing failed. " +
                        "Please click 'Reindex Documents' or restart the application.", 
                        8000, Notification.Position.TOP_CENTER);
                    notification.addThemeVariants(NotificationVariant.LUMO_WARNING);
                }
                
            } catch (IOException e) {
                var notification = Notification.show("❌ Failed to upload file: " + e.getMessage(), 
                    5000, Notification.Position.TOP_CENTER);
                notification.addThemeVariants(NotificationVariant.LUMO_ERROR);
            }
        });
        
        upload.addFileRejectedListener(event -> {
            var notification = Notification.show("❌ File rejected: " + event.getErrorMessage(), 
                5000, Notification.Position.TOP_CENTER);
            notification.addThemeVariants(NotificationVariant.LUMO_ERROR);
        });
        
        uploadSection.add(uploadHeader, uploadDescription, upload);
        add(uploadSection);
    }

    private void createChatArea() {
        // Chat controls
        var controlsLayout = new HorizontalLayout();
        controlsLayout.addClassNames(LumoUtility.Padding.Horizontal.LARGE, LumoUtility.Margin.Horizontal.AUTO,
                LumoUtility.MaxWidth.SCREEN_MEDIUM);
        
        var newChatButton = new Button("New Chat", VaadinIcon.REFRESH.create());
        newChatButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        newChatButton.addClickListener(e -> {
            chatId = UUID.randomUUID().toString();
            messageList.removeAll();
            focusMessageInput();
            
            // Add welcome message
            var welcomeMessage = new MarkdownMessage(
                "👋 **Welcome to Smart Document Assistant!**\n\n" +
                "Ask questions about your uploaded documents or try these examples:\n" +
                "- \"What are the main topics in my documents?\"\n" +
                "- \"Summarize the key points\"\n" +
                "- \"What does the document say about...?\"", 
                "Assistant");
            welcomeMessage.addClassName("welcome-message");
            messageList.add(welcomeMessage);
        });
        
        var reindexButton = new Button("Reindex Documents", VaadinIcon.DATABASE.create());
        reindexButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        reindexButton.addClickListener(e -> {
            try {
                reindexButton.setEnabled(false);
                reindexButton.setText("Reindexing...");
                
                documentService.reindexDocuments();
                
                var notification = Notification.show(
                    "✅ Documents reindexed successfully! You can now ask questions about newly uploaded documents.", 
                    5000, Notification.Position.TOP_CENTER);
                notification.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
                
                // Show current document count
                var docs = documentService.getUploadedDocuments();
                var docsMessage = new MarkdownMessage(
                    "🔄 **Documents reindexed successfully!**\n\n" +
                    "📄 **Available documents** (" + docs.size() + "):\n" +
                    docs.stream().map(doc -> "- " + doc).reduce("", (a, b) -> a + "\n" + b), 
                    "System");
                docsMessage.addClassName("system-message");
                messageList.add(docsMessage);
                
            } catch (Exception ex) {
                var notification = Notification.show("❌ Failed to reindex documents: " + ex.getMessage(), 
                    5000, Notification.Position.TOP_CENTER);
                notification.addThemeVariants(NotificationVariant.LUMO_ERROR);
            } finally {
                reindexButton.setEnabled(true);
                reindexButton.setText("Reindex Documents");
            }
        });
        
        var showDocsButton = new Button("Show Documents", VaadinIcon.FILE_TEXT.create());
        showDocsButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        showDocsButton.addClickListener(e -> {
            var docs = documentService.getUploadedDocuments();
            if (docs.isEmpty()) {
                var notification = Notification.show("📭 No documents found. Upload some documents first!", 
                    3000, Notification.Position.TOP_CENTER);
                notification.addThemeVariants(NotificationVariant.LUMO_CONTRAST);
            } else {
                var docsMessage = new MarkdownMessage(
                    "📄 **Available documents** (" + docs.size() + "):\n\n" +
                    docs.stream().map(doc -> "- " + doc).reduce("", (a, b) -> a + "\n" + b) +
                    "\n\n💡 **Ask questions like:**\n" +
                    "- \"What are the main topics in [document name]?\"\n" +
                    "- \"Summarize the content from all documents\"\n" +
                    "- \"Compare the information between documents\"", 
                    "System");
                docsMessage.addClassName("system-message");
                messageList.add(docsMessage);
            }
        });
        
        controlsLayout.add(newChatButton, reindexButton, showDocsButton);
        controlsLayout.setDefaultVerticalComponentAlignment(Alignment.CENTER);
        add(controlsLayout);
        
        // Message input
        messageInput.setWidthFull();
        messageInput.addClassNames(LumoUtility.Padding.Horizontal.LARGE, LumoUtility.Padding.Vertical.MEDIUM,
                LumoUtility.Margin.Horizontal.AUTO, LumoUtility.MaxWidth.SCREEN_MEDIUM);
        messageInput.addSubmitListener(e -> {
            var questionText = e.getValue();
            var question = new MarkdownMessage(questionText, "You");
            question.addClassName("you");
            var answer = new MarkdownMessage("Assistant");
            answer.getElement().executeJs("this.scrollIntoView()");

            messageList.add(question);
            messageList.add(answer);

            aiAssistant.chat(chatId, questionText)
                    .onNext(answer::appendMarkdownAsync)
                    .onError(err -> {
                        answer.appendMarkdownAsync("❌ **Error**: " + err.getMessage() + 
                            "\n\nPlease check your Gemini API key and try again.");
                    })
                    .start();
        });

        // Chat messages area
        var scroller = new Scroller(messageList);
        scroller.setWidthFull();
        scroller.addClassName(LumoUtility.AlignContent.END);
        addAndExpand(scroller);
        add(messageInput);
        
        // Add initial welcome message
        var welcomeMessage = new MarkdownMessage(
            "👋 **Welcome to Smart Document Assistant powered by Google Gemini!**\n\n" +
            "📤 **Upload documents** above or ask questions about existing documents.\n\n" +
            "💡 **Try asking:**\n" +
            "- \"What are the main features of this assistant?\"\n" +
            "- \"How much does Gemini cost compared to OpenAI?\"\n" +
            "- \"What is the free tier limit for Gemini?\"", 
            "Assistant");
        welcomeMessage.addClassName("welcome-message");
        messageList.add(welcomeMessage);
    }

    private void focusMessageInput() {
        messageInput.getElement().executeJs("requestAnimationFrame(() => this.querySelector('vaadin-text-area').focus() )");
    }
}
