package epub_translator_api.dto;

import java.time.LocalDateTime;
import java.util.UUID;
import epub_translator_api.model.JobStatus;
import epub_translator_api.model.TranslationJob;

public record TranslationJobResponse(
        UUID id,
        String originalFileName,
        String targetLanguage,
        JobStatus status,
        Integer progress,
        String errorMessage,
        LocalDateTime createdAt) {

    public static TranslationJobResponse fromEntity(TranslationJob job){
        return new TranslationJobResponse(
        job.getId(),
        job.getOriginalFileName(),
        job.getTargetLanguage(),
        job.getStatus(),
        job.getProgress(),
        job.getErrorMessage(),
        job.getCreatedAt()
    );
        
    }

}
