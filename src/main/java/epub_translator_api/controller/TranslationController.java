package epub_translator_api.controller;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import epub_translator_api.dto.TranslationJobResponse;
import epub_translator_api.service.TranslationService;

@RestController
@RequestMapping("/api/translations")
public class TranslationController {

    private final TranslationService service;

    public TranslationController(TranslationService service){
        this.service = service;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<TranslationJobResponse> uploadEpub(
        @RequestParam("file") MultipartFile file,
        @RequestParam("targetLanguage") String targetLanguage
    ){
        TranslationJobResponse response = service.createJob(file, targetLanguage);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }


    @GetMapping("{id}")
    public ResponseEntity<TranslationJobResponse> getJobStatus(@PathVariable UUID id){
        TranslationJobResponse response = service.getJobById(id);
        return ResponseEntity.ok(response);
    }


    
}
