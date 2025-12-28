package run.halo.plugin.pdfexport.handler;

import java.util.Objects;
import org.pf4j.Extension;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import run.halo.app.theme.ReactivePostContentHandler;

@Component
@Extension
public class PostContentHandler implements ReactivePostContentHandler {

    private static final String BUTTON_TEMPLATE =
        "<div class=\"pdf-export-container\" style=\"margin-top: 20px; padding: 10px; "
            + "border-top: 1px solid #eee; text-align: right;\">"
            + "<a href=\"/pdf-export/posts/%s/download\" "
            + "style=\"display: inline-block; padding: 8px 16px; background-color: #007bff;"
            + " color: white; text-decoration: none; border-radius: 4px; font-size: 14px;\">"
            + "导出为 PDF</a></div>";

    @Override
    public Mono<PostContentContext> handle(PostContentContext context) {
        Objects.requireNonNull(context, "context must not be null");
        var postName = context.getPost().getMetadata().getName();
        var buttonHtml = BUTTON_TEMPLATE.formatted(postName);
        context.setContent(context.getContent() + buttonHtml);
        return Mono.just(context);
    }
}
