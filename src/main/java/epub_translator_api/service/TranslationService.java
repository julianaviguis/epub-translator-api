package epub_translator_api.service;

import epub_translator_api.dto.TranslationJobResponse;
import epub_translator_api.model.JobStatus;
import epub_translator_api.model.TranslationJob;
import epub_translator_api.repository.TranslationJobRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.NoSuchElementException;
import java.util.UUID;

@Service
public class TranslationService {

    private final TranslationJobRepository repository;
    private final EpubProcessorService epubProcessorService;

    @Value("${app.storage.upload-dir}")
    private String uploadDir;

    @Value("${app.storage.output-dir}")
    private String outputDir;

    public TranslationService(TranslationJobRepository repository, EpubProcessorService epubProcessorService) {
        this.repository = repository;
        this.epubProcessorService = epubProcessorService;
    }

    public TranslationJobResponse createJob(MultipartFile file, String targetLanguage) {
        validateFile(file);

        TranslationJob savedJob;
        Path inputFilePath;

        try {
            Path uploadPath = Paths.get(uploadDir);
            Files.createDirectories(uploadPath);

            String storedFileName = UUID.randomUUID() + ".epub";
            inputFilePath = uploadPath.resolve(storedFileName);

            Files.copy(file.getInputStream(), inputFilePath, StandardCopyOption.REPLACE_EXISTING);

            TranslationJob job = new TranslationJob();
            job.setOriginalFileName(file.getOriginalFilename());
            job.setTargetLanguage(targetLanguage);
            job.setOriginalFilePath(inputFilePath.toString());
            job.setStatus(JobStatus.PENDING);
            job.setProgress(0);
            job.setCreatedAt(LocalDateTime.now());

            savedJob = repository.save(job);
        } catch (IOException e) {
            throw new RuntimeException("Failed to store EPUB file on server.", e);
        }

        try {
            savedJob.setStatus(JobStatus.PROCESSING);
            savedJob = repository.save(savedJob);

            Path outputDirectory = Paths.get(outputDir);
            Files.createDirectories(outputDirectory);

            String outputFileName = savedJob.getId() + "_" + targetLanguage + ".epub";
            Path outputFilePath = outputDirectory.resolve(outputFileName);

            epubProcessorService.processEpub(
                    inputFilePath,
                    outputFilePath,
                    text -> "[" + targetLanguage + "] " + text
            );

            savedJob.setTranslatedFilePath(outputFilePath.toString());
            savedJob.setStatus(JobStatus.COMPLETED);
            savedJob.setProgress(100);
            savedJob = repository.save(savedJob);

            return TranslationJobResponse.fromEntity(savedJob);
        } catch (Exception e) {
            savedJob.setStatus(JobStatus.FAILED);
            repository.save(savedJob);
            throw new RuntimeException("Failed to process EPUB file.", e);
        }
    }

    public TranslationJobResponse getJobById(UUID id) {
        TranslationJob job = repository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Translation job not found."));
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