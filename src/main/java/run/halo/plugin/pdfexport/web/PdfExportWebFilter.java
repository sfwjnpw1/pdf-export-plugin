package run.halo.plugin.pdfexport.web;

import static org.springframework.http.HttpHeaders.CONTENT_DISPOSITION;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;
import run.halo.app.content.PostContentService;
import run.halo.app.core.extension.content.Post;
import run.halo.app.extension.ReactiveExtensionClient;
import run.halo.app.security.AdditionalWebFilter;
import run.halo.plugin.pdfexport.service.PdfService;

@Component
public class PdfExportWebFilter implements AdditionalWebFilter {

    private static final Pattern DOWNLOAD_PATH =
        Pattern.compile("^/pdf-export/posts/(?<name>[^/]+)/download$");
    private static final Logger log = LoggerFactory.getLogger(PdfExportWebFilter.class);

    private final ReactiveExtensionClient extensionClient;
    private final PostContentService postContentService;
    private final PdfService pdfService;

    public PdfExportWebFilter(ReactiveExtensionClient extensionClient,
        PostContentService postContentService,
        PdfService pdfService) {
        this.extensionClient = extensionClient;
        this.postContentService = postContentService;
        this.pdfService = pdfService;
        log.info("PdfExportWebFilter initialized");
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        if (exchange.getRequest().getMethod() != HttpMethod.GET) {
            return chain.filter(exchange);
        }
        var path = exchange.getRequest().getPath().pathWithinApplication().value();
        Matcher matcher = DOWNLOAD_PATH.matcher(path);
        if (!matcher.matches()) {
            return chain.filter(exchange);
        }
        String name = matcher.group("name");
        ServerHttpResponse response = exchange.getResponse();
        return extensionClient.fetch(Post.class, name)
            .switchIfEmpty(Mono.error(new ResourceNotFoundException(
                "Post %s not found".formatted(name))))
            .flatMap(post -> postContentService.getReleaseContent(name)
                .switchIfEmpty(Mono.error(new ResourceNotFoundException(
                    "Release content not found for post %s".formatted(name))))
                .flatMap(content -> Mono.fromCallable(() ->
                        pdfService.generatePdf(post.getSpec().getTitle(), content.getContent()))
                    .subscribeOn(Schedulers.boundedElastic())
                    .flatMap(bytes -> writePdf(response, post.getSpec().getTitle(), bytes))))
            .onErrorResume(ResourceNotFoundException.class, ex -> {
                log.warn(ex.getMessage());
                return writeNotFound(response);
            })
            .onErrorResume(ex -> {
                log.error("Failed to render PDF for post {}", name, ex);
                return writeServerError(response);
            });
    }

    private Mono<Void> writePdf(ServerHttpResponse response, String title, byte[] pdfBytes) {
        response.setStatusCode(HttpStatus.OK);
        response.getHeaders().setContentType(MediaType.APPLICATION_PDF);
        response.getHeaders().set(CONTENT_DISPOSITION,
            "attachment; filename=\"" +
                URLEncoder.encode(title + ".pdf", StandardCharsets.UTF_8) + "\"");
        response.getHeaders().setContentLength(pdfBytes.length);
        return response.writeWith(Mono.just(response.bufferFactory().wrap(pdfBytes)));
    }

    private Mono<Void> writeNotFound(ServerHttpResponse response) {
        response.setStatusCode(HttpStatus.NOT_FOUND);
        return response.setComplete();
    }

    private Mono<Void> writeServerError(ServerHttpResponse response) {
        response.setStatusCode(HttpStatus.INTERNAL_SERVER_ERROR);
        return response.setComplete();
    }

    private static class ResourceNotFoundException extends RuntimeException {
        ResourceNotFoundException(String message) {
            super(message);
        }
    }
}
