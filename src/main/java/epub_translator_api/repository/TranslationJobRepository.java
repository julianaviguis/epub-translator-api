package epub_translator_api.repository;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import epub_translator_api.model.TranslationJob;

public interface TranslationJobRepository extends JpaRepository<TranslationJob, UUID> {
    
}
