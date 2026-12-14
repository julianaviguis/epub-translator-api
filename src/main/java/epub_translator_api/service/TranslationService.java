package epub_translator_api.service;
import epub_translator_api.model.JobStatus;
import epub_translator_api.model.TranslationJob;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.NoSuchElementException;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import epub_translator_api.dto.TranslationJobResponse;
import epub_translator_api.repository.TranslationJobRepository;

@Service
public class TranslationService {

    private final TranslationJobRepository repository;

    @Value("${app.storage.upload-dir}")
    private String uploadDir;

    public TranslationService(TranslationJobRepository repository) {
        this.repository = repository;
    }

    public TranslationJobResponse createJob(MultipartFile file, String targetLanguage) {
        validateFile(file);

        try{
            Path uploadPath = Paths.get(uploadDir);
            Files.createDirectories(uploadPath);

            String storedFileName = UUID.randomUUID() + ".epub";
            Path filePath = uploadPath.resolve(storedFileName);

            Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

            TranslationJob job = new TranslationJob();
            job.setOriginalFileName(file.getOriginalFilename());
            job.setTargetLanguage(targetLanguage);
            job.setOriginalFilePath(filePath.toString());
            job.setStatus(JobStatus.PENDING);
            job.setProgress(0);
            job.setCreatedAt(LocalDateTime.now());

            TranslationJob savedJob = repository.save(job);
            return TranslationJobResponse.fromEntity(savedJob);
        } catch (IOException e) {
            throw new RuntimeException("Failed to store EPUB file on server.", e);
        }
    }
    

    public TranslationJobResponse getJobById(UUID id){   
        TranslationJob job = repository.findById(id)
                .orElseThrow(()-> new NoSuchElementException("Translation job not found."));
           return TranslationJobResponse.fromEntity(job);
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File must not be empty.");
        }

        String fileName = file.getOriginalFilename();
        if (fileName == null || !fileName.toLowerCase().endsWith(".epub")) {
            throw new IllegalArgumentException("Only .epub files are supported.");
        }
    }

}
