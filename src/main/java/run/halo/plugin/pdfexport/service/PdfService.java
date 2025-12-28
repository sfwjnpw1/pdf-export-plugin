package run.halo.plugin.pdfexport.service;

import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.springframework.stereotype.Service;

@Service
public class PdfService {

    private static final String HTML_TEMPLATE = """
        <html><head><meta charset='UTF-8'><title>{{title}}</title>
        <style>
          body { font-family: Arial, sans-serif; line-height: 1.6; padding: 20px; }
          h1 { text-align: center; color: #333; }
          img { max-width: 100%; height: auto; }
          pre { background: #f4f4f4; padding: 10px; border-radius: 5px; overflow-x: auto; }
          code { font-family: 'Courier New', Courier, monospace; }
        </style>
        </head><body><h1>{{title}}</h1><div>{{content}}</div></body></html>
        """;

    public byte[] generatePdf(String title, String contentHtml) throws IOException {
        String safeTitle = title == null ? "" : title;
        String safeContent = contentHtml == null ? "" : contentHtml;
        String html = HTML_TEMPLATE.replace("{{title}}", safeTitle)
            .replace("{{content}}", safeContent);
        Document document = Jsoup.parse(html, "UTF-8");
        document.outputSettings().syntax(Document.OutputSettings.Syntax.xml);

        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.useFastMode();
            builder.withHtmlContent(document.html(), null);
            builder.toStream(output);
            builder.run();
            return output.toByteArray();
        } catch (Exception ex) {
            throw new IOException("Failed to generate PDF", ex);
        }
    }
}
