package epub_translator_api.service;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.TextNode;
import org.jsoup.parser.Parser;
import org.springframework.stereotype.Service;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.UnaryOperator;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

@Service
public class EpubProcessorService {

    public void processEpub(Path inputEpubPath, Path outputEpubPath, UnaryOperator<String> textTranslator)
            throws IOException {
        Files.createDirectories(outputEpubPath.getParent());

        try (InputStream fileIn = Files.newInputStream(inputEpubPath);
                ZipInputStream zipIn = new ZipInputStream(fileIn);
                OutputStream fileOut = Files.newOutputStream(outputEpubPath);
                ZipOutputStream zipOut = new ZipOutputStream(fileOut)) {

            ZipEntry entry;
            while ((entry = zipIn.getNextEntry()) != null) {
                String entryName = entry.getName();
                byte[] rawBytes = zipIn.readAllBytes();

                if ("mimetype".equals(entryName)) {
                    writeUncompressedEntry(zipOut, entryName, rawBytes);
                } else if (isHtmlContent(entryName)) {
                    String originalHtml = new String(rawBytes, StandardCharsets.UTF_8);
                    String translatedHtml = translateHtmlContent(originalHtml, textTranslator);
                    writeCompressedEntry(zipOut, entryName, translatedHtml.getBytes(StandardCharsets.UTF_8));
                } else {
                    writeCompressedEntry(zipOut, entryName, rawBytes);
                }

                zipIn.closeEntry();
            }
        }
    }

    private boolean isHtmlContent(String entryName) {
        String lower = entryName.toLowerCase();
        return lower.endsWith(".xhtml") || lower.endsWith(".html") || lower.endsWith(".htm");
    }

    private String translateHtmlContent(String html, UnaryOperator<String> textTranslator) {
        Document doc = Jsoup.parse(html, "", Parser.xmlParser());
        doc.outputSettings().prettyPrint(false);

        for (Element element : doc.getAllElements()) {
            for (TextNode textNode : element.textNodes()) {
                String originalText = textNode.getWholeText();
                if (!originalText.trim().isEmpty()) {
                    String translatedText = textTranslator.apply(originalText);
                    textNode.text(translatedText);
                }
            }
        }

        return doc.outerHtml();
    }

    private void writeUncompressedEntry(ZipOutputStream zipOut, String name, byte[] data) throws IOException {
        ZipEntry entry = new ZipEntry(name);
        entry.setMethod(ZipEntry.STORED);
        entry.setSize(data.length);
        entry.setCompressedSize(data.length);

        CRC32 crc = new CRC32();
        crc.update(data);
        entry.setCrc(crc.getValue());

        zipOut.putNextEntry(entry);
        zipOut.write(data);
        zipOut.closeEntry();
    }

    private void writeCompressedEntry(ZipOutputStream zipOut, String name, byte[] data) throws IOException {
        ZipEntry entry = new ZipEntry(name);
        zipOut.putNextEntry(entry);
        zipOut.write(data);
        zipOut.closeEntry();
    }
}